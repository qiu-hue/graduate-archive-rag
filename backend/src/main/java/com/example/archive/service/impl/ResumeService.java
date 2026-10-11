package com.example.archive.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.archive.common.AppConstants;
import com.example.archive.common.BusinessException;
import com.example.archive.common.ResultCode;
import com.example.archive.entity.ArchiveMaterial;
import com.example.archive.entity.Grade;
import com.example.archive.entity.RewardPunishment;
import com.example.archive.entity.Student;
import com.example.archive.mapper.ArchiveMaterialMapper;
import com.example.archive.mapper.GradeMapper;
import com.example.archive.mapper.RewardPunishmentMapper;
import com.example.archive.mapper.StudentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.openxml4j.exceptions.InvalidFormatException;
import org.apache.poi.util.Units;
import org.apache.poi.xwpf.usermodel.Document;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class ResumeService {

    private static final Path AVATAR_DIR = Paths.get(System.getProperty("user.dir"), "upload-dir", "avatars");
    private static final Set<String> AVATAR_EXTENSIONS = Set.of("jpg", "jpeg", "png");
    private static final long MAX_AVATAR_SIZE = 5 * 1024 * 1024;
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final List<String> MATERIAL_ORDER = List.of(
            AppConstants.MaterialType.INTERNSHIP_REPORT,
            AppConstants.MaterialType.GRADE_REPORT,
            AppConstants.MaterialType.GRADUATION_FORM,
            AppConstants.MaterialType.PHYSICAL_EXAM,
            AppConstants.MaterialType.REWARD_CERT,
            AppConstants.MaterialType.DISCIPLINE_DOC,
            AppConstants.MaterialType.OTHER
    );

    private final StudentMapper studentMapper;
    private final GradeMapper gradeMapper;
    private final RewardPunishmentMapper rewardMapper;
    private final ArchiveMaterialMapper materialMapper;
    private final StudentService studentService;
    private final DeepSeekResumeClient deepSeekResumeClient;

    public Map<String, Object> buildProfile(Long studentId) {
        Student student = requireStudent(studentId);
        List<Grade> grades = gradeMapper.selectList(new LambdaQueryWrapper<Grade>()
                .eq(Grade::getStudentId, studentId)
                .orderByAsc(Grade::getSemester)
                .orderByAsc(Grade::getCourseName));
        List<RewardPunishment> rewards = rewardMapper.selectList(new LambdaQueryWrapper<RewardPunishment>()
                .eq(RewardPunishment::getStudentId, studentId)
                .orderByDesc(RewardPunishment::getIssueDate)
                .orderByDesc(RewardPunishment::getCreatedAt));
        List<ArchiveMaterial> materials = materialMapper.selectList(new LambdaQueryWrapper<ArchiveMaterial>()
                .eq(ArchiveMaterial::getStudentId, studentId)
                .orderByDesc(ArchiveMaterial::getCreatedAt));
        Map<String, Object> progress = studentService.getArchiveProgress(studentId);

        List<Map<String, Object>> courses = buildCourses(grades);
        double creditTotal = grades.stream()
                .map(Grade::getCredit)
                .filter(java.util.Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .sum();
        Double averageScore = averageScore(grades);
        List<String> skills = buildSkills(grades, rewards);
        List<Map<String, Object>> rewardRows = buildRewards(rewards);
        List<Map<String, Object>> materialRows = buildMaterials(materials);
        List<Map<String, Object>> experiences = buildExperiences(progress, materials, grades, creditTotal, rewardRows);
        List<String> warnings = buildWarnings(student, grades, averageScore, progress);

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("courseCount", grades.size());
        stats.put("creditTotal", decimal(creditTotal));
        stats.put("averageScore", averageScore == null ? null : decimal(averageScore));
        stats.put("rewardCount", rewardRows.size());
        stats.put("materialCount", materialRows.size());
        stats.put("archivedMaterialCount", progress.getOrDefault("archivedMaterialCount", 0));
        stats.put("totalRequiredMaterials", progress.getOrDefault("totalRequiredMaterials", 0));
        stats.put("archiveCompletenessRate", progress.getOrDefault("archiveCompletenessRate", 0));
        stats.put("archiveCompleteness", progress.getOrDefault("archiveCompleteness", "0/0"));

        Map<String, Object> studentData = new LinkedHashMap<>();
        studentData.put("id", student.getId());
        studentData.put("studentNo", safe(student.getStudentNo()));
        studentData.put("name", safe(student.getName()));
        studentData.put("gender", safe(student.getGender()));
        studentData.put("college", safe(student.getCollege()));
        studentData.put("major", safe(student.getMajor()));
        studentData.put("className", safe(student.getClassName()));
        studentData.put("enrollmentYear", student.getEnrollmentYear());
        studentData.put("graduationYear", student.getGraduationYear());
        studentData.put("phone", safe(student.getPhone()));
        studentData.put("email", safe(student.getEmail()));
        studentData.put("avatarAvailable", StringUtils.hasText(student.getAvatarPath()));

        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("student", studentData);
        profile.put("summary", buildSummary(student, stats, rewardRows));
        profile.put("skills", skills);
        profile.put("courses", courses);
        profile.put("rewards", rewardRows);
        profile.put("experiences", experiences);
        profile.put("materials", materialRows);
        profile.put("stats", stats);
        profile.put("warnings", warnings);
        applyAiContent(profile);
        profile.put("generatedAt", LocalDateTime.now().format(DATE_TIME_FORMATTER));
        return profile;
    }

    private void applyAiContent(Map<String, Object> profile) {
        deepSeekResumeClient.enhance(profile).ifPresentOrElse(content -> {
            if (StringUtils.hasText(content.summary())) {
                profile.put("summary", content.summary());
            }
            if (!content.skills().isEmpty()) {
                profile.put("skills", content.skills());
            }
            if (!content.experiences().isEmpty()) {
                profile.put("experiences", content.experiences());
            }
            profile.put("aiGenerated", true);
            profile.put("aiModel", content.model());
            profile.put("generationMode", "deepseek");
        }, () -> {
            profile.put("aiGenerated", false);
            profile.put("generationMode", "local");
        });
    }

    public Map<String, Object> saveAvatar(Long studentId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请选择头像文件");
        }
        if (file.getSize() > MAX_AVATAR_SIZE) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "头像大小不能超过5MB");
        }

        String extension = extension(file.getOriginalFilename());
        if (!AVATAR_EXTENSIONS.contains(extension)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "头像仅支持 JPG、JPEG、PNG 格式");
        }
        try {
            if (ImageIO.read(file.getInputStream()) == null) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "头像文件无法识别，请重新选择图片");
            }
        } catch (IOException e) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "头像文件读取失败");
        }

        Student student = requireStudent(studentId);
        String storedName = studentId + "-" + UUID.randomUUID() + "." + extension;
        Path target = AVATAR_DIR.resolve(storedName).normalize();
        try {
            Files.createDirectories(AVATAR_DIR);
            file.transferTo(target);
        } catch (IOException e) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "头像保存失败");
        }

        String oldPath = student.getAvatarPath();
        student.setAvatarPath("avatars/" + storedName);
        studentMapper.updateById(student);
        deleteAvatarFile(oldPath, storedName);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("avatarAvailable", true);
        result.put("avatarPath", student.getAvatarPath());
        return result;
    }

    public Path getAvatarPath(Long studentId) {
        Student student = requireStudent(studentId);
        if (!StringUtils.hasText(student.getAvatarPath())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "尚未上传头像");
        }
        Path path = resolveStoredPath(student.getAvatarPath());
        if (!Files.exists(path)) {
            log.warn("头像文件未找到: {}", path.toAbsolutePath());
            throw new BusinessException(ResultCode.NOT_FOUND, "头像文件不存在");
        }
        return path;
    }

    public byte[] generateDocx(Long studentId) {
        return generateDocx(studentId, buildProfile(studentId));
    }

    public byte[] generateDocx(Long studentId, Map<String, Object> profile) {
        try (XWPFDocument document = new XWPFDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            writeDocument(document, profile, studentId);
            document.write(output);
            return output.toByteArray();
        } catch (IOException | InvalidFormatException e) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "简历生成失败");
        }
    }

    private Student requireStudent(Long studentId) {
        if (studentId == null || studentId <= 0) {
            throw new BusinessException(ResultCode.FORBIDDEN, "当前账号未关联学生信息");
        }
        Student student = studentMapper.selectById(studentId);
        if (student == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "学生信息不存在");
        }
        return student;
    }

    private List<Map<String, Object>> buildCourses(List<Grade> grades) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Grade grade : grades) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("courseName", safe(grade.getCourseName()));
            row.put("courseNature", safe(grade.getCourseNature()));
            row.put("score", safe(grade.getScore()));
            row.put("credit", grade.getCredit());
            row.put("semester", safe(grade.getSemester()));
            row.put("scoreValue", numericScore(grade.getScore()));
            rows.add(row);
        }
        rows.sort(Comparator.comparingDouble(row -> -valueAsDouble(row.get("scoreValue"))));
        return rows;
    }

    private List<Map<String, Object>> buildRewards(List<RewardPunishment> rewards) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (RewardPunishment reward : rewards) {
            if (!"奖励".equals(reward.getType())) continue;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", safe(reward.getName()));
            row.put("level", safe(reward.getLevel()));
            row.put("issuingUnit", safe(reward.getIssuingUnit()));
            row.put("issueDate", reward.getIssueDate() == null ? "" : reward.getIssueDate().format(DATE_FORMATTER));
            row.put("remark", safe(reward.getRemark()));
            rows.add(row);
        }
        return rows;
    }

    private List<Map<String, Object>> buildMaterials(List<ArchiveMaterial> materials) {
        Map<String, ArchiveMaterial> latestByType = new LinkedHashMap<>();
        for (ArchiveMaterial material : materials) {
            latestByType.putIfAbsent(material.getMaterialType(), material);
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        for (String type : MATERIAL_ORDER) {
            ArchiveMaterial material = latestByType.get(type);
            if (material == null) continue;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("materialType", type);
            row.put("name", AppConstants.MaterialType.LABELS.getOrDefault(type, type));
            row.put("fileName", safe(material.getFileName()));
            row.put("status", safe(material.getReviewStatus()));
            row.put("uploadTime", material.getCreatedAt() == null ? "" : material.getCreatedAt().format(DATE_TIME_FORMATTER));
            row.put("archived", AppConstants.ReviewStatus.ARCHIVED.equals(material.getReviewStatus()));
            rows.add(row);
        }
        return rows;
    }

    private List<Map<String, Object>> buildExperiences(Map<String, Object> progress,
                                                        List<ArchiveMaterial> materials,
                                                        List<Grade> grades,
                                                        double creditTotal,
                                                        List<Map<String, Object>> rewards) {
        List<Map<String, Object>> experiences = new ArrayList<>();
        Map<String, ArchiveMaterial> latestByType = new LinkedHashMap<>();
        for (ArchiveMaterial material : materials) {
            latestByType.putIfAbsent(material.getMaterialType(), material);
        }

        ArchiveMaterial internship = latestByType.get(AppConstants.MaterialType.INTERNSHIP_REPORT);
        if (internship != null) {
            experiences.add(experience(
                    "毕业实习",
                    month(internship.getCreatedAt()),
                    "完成毕业实习并提交实习报告，材料当前状态为" + safe(internship.getReviewStatus()) + "。"
            ));
        }

        if (!grades.isEmpty()) {
            experiences.add(experience(
                    "专业课程学习",
                    academicPeriod(grades),
                    "完成 " + grades.size() + " 门课程学习，累计取得 " + decimal(creditTotal) + " 学分。"
            ));
        }

        for (Map<String, Object> reward : rewards) {
            experiences.add(experience(
                    safe(reward.get("name")),
                    safe(reward.get("issueDate")),
                    safe(reward.get("issuingUnit")) + "颁发，荣誉等级：" + safe(reward.get("level")) + "。"
            ));
        }

        if (experiences.isEmpty()) {
            experiences.add(experience(
                    "在校经历",
                    "",
                    "暂无可用经历数据，后续可根据归档材料继续完善。"
            ));
        }
        return experiences;
    }

    private Map<String, Object> experience(String title, String period, String description) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("title", title);
        row.put("period", period);
        row.put("description", description);
        return row;
    }

    private List<String> buildSkills(List<Grade> grades, List<RewardPunishment> rewards) {
        Map<String, String> keywordSkills = new LinkedHashMap<>();
        keywordSkills.put("Java", "Java");
        keywordSkills.put("Spring", "Spring");
        keywordSkills.put("Vue", "Vue");
        keywordSkills.put("前端", "前端开发");
        keywordSkills.put("数据库", "数据库");
        keywordSkills.put("MySQL", "MySQL");
        keywordSkills.put("数据结构", "数据结构");
        keywordSkills.put("算法", "算法");
        keywordSkills.put("软件工程", "软件工程");
        keywordSkills.put("计算机网络", "计算机网络");
        keywordSkills.put("操作系统", "操作系统");
        keywordSkills.put("Python", "Python");
        keywordSkills.put("机器学习", "机器学习");
        keywordSkills.put("人工智能", "人工智能");
        keywordSkills.put("测试", "软件测试");
        keywordSkills.put("项目管理", "项目管理");

        LinkedHashSet<String> skills = new LinkedHashSet<>();
        for (Grade grade : grades) {
            String courseName = safe(grade.getCourseName());
            for (Map.Entry<String, String> entry : keywordSkills.entrySet()) {
                if (courseName.contains(entry.getKey())) {
                    skills.add(entry.getValue());
                }
            }
        }
        for (RewardPunishment reward : rewards) {
            String rewardName = safe(reward.getName());
            if (rewardName.contains("竞赛")) skills.add("学科竞赛");
            if (rewardName.contains("奖学金")) skills.add("持续学习");
            if (rewardName.contains("优秀")) skills.add("综合表现");
        }
        if (skills.isEmpty()) {
            skills.add("专业基础");
            skills.add("自主学习");
            skills.add("团队协作");
        }
        return skills.stream().limit(8).toList();
    }

    private String buildSummary(Student student, Map<String, Object> stats, List<Map<String, Object>> rewards) {
        String major = StringUtils.hasText(student.getMajor()) ? student.getMajor() : "所学专业";
        StringBuilder summary = new StringBuilder();
        summary.append(safe(student.getName())).append("，").append(major).append("毕业生");
        if (student.getGraduationYear() != null) {
            summary.append("（").append(student.getGraduationYear()).append("届）");
        }
        summary.append("。");

        int courseCount = valueAsInt(stats.get("courseCount"));
        if (courseCount > 0) {
            summary.append("在校期间完成 ").append(courseCount).append(" 门课程，累计取得 ")
                    .append(stats.get("creditTotal")).append(" 学分");
            Object average = stats.get("averageScore");
            if (average != null) {
                summary.append("，百分制课程平均 ").append(average).append(" 分");
            }
            summary.append("。");
        }
        if (!rewards.isEmpty()) {
            summary.append("获得 ").append(rewards.size()).append(" 项校级及以上奖励");
            List<String> names = rewards.stream()
                    .map(item -> safe(item.get("name")))
                    .filter(StringUtils::hasText)
                    .limit(3)
                    .toList();
            if (!names.isEmpty()) {
                summary.append("，包括").append(String.join("、", names));
            }
            summary.append("。");
        }
        Object completenessRate = stats.get("archiveCompletenessRate");
        if (valueAsInt(completenessRate) >= 100) {
            summary.append("毕业生档案材料齐全，已完成归档。");
        } else {
            summary.append("毕业生档案正在持续完善中。");
        }
        return summary.toString();
    }

    private List<String> buildWarnings(Student student,
                                       List<Grade> grades,
                                       Double averageScore,
                                       Map<String, Object> progress) {
        List<String> warnings = new ArrayList<>();
        if (!StringUtils.hasText(student.getPhone())) warnings.add("联系电话尚未完善");
        if (!StringUtils.hasText(student.getEmail())) warnings.add("电子邮箱尚未完善");
        if (grades.isEmpty()) warnings.add("暂无课程成绩数据");
        if (averageScore == null && !grades.isEmpty()) warnings.add("当前成绩暂无可计算的百分制数据");
        if (valueAsInt(progress.get("archiveCompletenessRate")) < 100) {
            warnings.add("部分必需归档材料尚未完成归档");
        }
        return warnings;
    }

    private Double averageScore(List<Grade> grades) {
        return grades.stream()
                .map(grade -> numericScore(grade.getScore()))
                .filter(java.util.Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0);
    }

    private Double numericScore(String score) {
        if (!StringUtils.hasText(score)) return null;
        String value = score.trim();
        try {
            return new BigDecimal(value).doubleValue();
        } catch (NumberFormatException ignored) {
            return switch (value) {
                case "优秀", "优" -> 95.0;
                case "良好", "良" -> 85.0;
                case "中等", "中" -> 75.0;
                case "及格" -> 65.0;
                case "不及格" -> 50.0;
                default -> null;
            };
        }
    }

    private String academicPeriod(List<Grade> grades) {
        String first = grades.stream()
                .map(Grade::getSemester)
                .filter(StringUtils::hasText)
                .min(String::compareTo)
                .orElse("");
        String last = grades.stream()
                .map(Grade::getSemester)
                .filter(StringUtils::hasText)
                .max(String::compareTo)
                .orElse("");
        if (!StringUtils.hasText(first)) return "";
        return first.equals(last) ? first : first + " 至 " + last;
    }

    private String month(LocalDateTime time) {
        return time == null ? "" : DateTimeFormatter.ofPattern("yyyy-MM").format(time);
    }

    private void writeDocument(XWPFDocument document, Map<String, Object> profile, Long studentId)
            throws IOException, InvalidFormatException {
        Map<String, Object> student = objectMap(profile.get("student"));
        Map<String, Object> stats = objectMap(profile.get("stats"));
        List<Map<String, Object>> courses = mapList(profile.get("courses"));
        List<Map<String, Object>> rewards = mapList(profile.get("rewards"));
        List<Map<String, Object>> experiences = mapList(profile.get("experiences"));
        List<Map<String, Object>> materials = mapList(profile.get("materials"));
        List<String> skills = stringList(profile.get("skills"));
        List<String> warnings = stringList(profile.get("warnings"));

        addTitle(document, "个 人 简 历");
        writeHeaderTable(document, student, studentId);
        addSection(document, "个人简介");
        addText(document, safe(profile.get("summary")));

        addSection(document, "教育背景");
        addLabelValue(document, "学校/学院", safe(student.get("college")));
        addLabelValue(document, "专业", safe(student.get("major")));
        addLabelValue(document, "班级", safe(student.get("className")));
        addLabelValue(document, "在校时间", academicYears(student));

        addSection(document, "专业技能");
        addText(document, skills.isEmpty() ? "暂无技能标签" : String.join(" · ", skills));

        addSection(document, "核心课程");
        if (courses.isEmpty()) {
            addText(document, "暂无课程数据");
        } else {
            courses.stream().limit(10).forEach(course -> addBullet(
                    document,
                    safe(course.get("courseName")) + "　" + safe(course.get("score")) + "分　"
                            + (course.get("credit") == null ? "" : course.get("credit") + "学分")
            ));
        }

        addSection(document, "实习与实践");
        if (experiences.isEmpty()) {
            addText(document, "暂无实习与实践记录");
        } else {
            experiences.stream().limit(8).forEach(experience -> addBullet(
                    document,
                    safe(experience.get("title")) + "　" + safe(experience.get("period")) + "　"
                            + safe(experience.get("description"))
            ));
        }

        addSection(document, "荣誉奖励");
        if (rewards.isEmpty()) {
            addText(document, "暂无奖励记录");
        } else {
            rewards.forEach(reward -> addBullet(
                    document,
                    safe(reward.get("issueDate")) + "　" + safe(reward.get("name")) + "　"
                            + safe(reward.get("level")) + "　" + safe(reward.get("issuingUnit"))
            ));
        }

        addSection(document, "档案材料摘要");
        if (materials.isEmpty()) {
            addText(document, "暂无归档材料");
        } else {
            materials.forEach(material -> addBullet(
                    document,
                    safe(material.get("name")) + "　" + safe(material.get("status")) + "　"
                            + safe(material.get("uploadTime"))
            ));
        }

        if (!warnings.isEmpty()) {
            addSection(document, "信息完善提示");
            addText(document, String.join("；", warnings));
        }

        addText(document, "");
        addText(document, "课程统计：" + safe(stats.get("courseCount")) + " 门，累计学分："
                + safe(stats.get("creditTotal")) + "，档案完整度："
                + valueAsInt(stats.get("archiveCompletenessRate")) + "%");
    }

    private void writeHeaderTable(XWPFDocument document, Map<String, Object> student, Long studentId)
            throws IOException, InvalidFormatException {
        XWPFTable table = document.createTable(1, 2);
        table.setWidth("100%");
        table.getRow(0).getCell(0).setWidth("24%");
        table.getRow(0).getCell(1).setWidth("76%");

        XWPFTableCell avatarCell = table.getRow(0).getCell(0);
        XWPFParagraph avatarParagraph = avatarCell.getParagraphs().get(0);
        avatarParagraph.setAlignment(ParagraphAlignment.CENTER);
        XWPFRun avatarRun = avatarParagraph.createRun();
        Path avatarPath = resolveAvatarIfPresent(studentId);
        if (avatarPath != null) {
            try (InputStream input = Files.newInputStream(avatarPath)) {
                int pictureType = avatarPath.toString().toLowerCase().endsWith(".png")
                        ? Document.PICTURE_TYPE_PNG
                        : Document.PICTURE_TYPE_JPEG;
                avatarRun.addPicture(input, pictureType, "avatar", Units.toEMU(88), Units.toEMU(112));
            }
        } else {
            setRunStyle(avatarRun, "微软雅黑", 11, false, "8A94A6");
            avatarRun.setText("暂无头像");
        }

        XWPFTableCell infoCell = table.getRow(0).getCell(1);
        XWPFParagraph nameParagraph = infoCell.getParagraphs().get(0);
        XWPFRun nameRun = nameParagraph.createRun();
        setRunStyle(nameRun, "微软雅黑", 20, true, "17324D");
        nameRun.setText(safe(student.get("name")));

        XWPFParagraph metaParagraph = infoCell.addParagraph();
        XWPFRun metaRun = metaParagraph.createRun();
        setRunStyle(metaRun, "微软雅黑", 10, false, "52637A");
        metaRun.setText("学号：" + safe(student.get("studentNo")) + "　性别：" + safe(student.get("gender")));

        XWPFParagraph contactParagraph = infoCell.addParagraph();
        XWPFRun contactRun = contactParagraph.createRun();
        setRunStyle(contactRun, "微软雅黑", 10, false, "52637A");
        contactRun.setText("电话：" + safe(student.get("phone")) + "　邮箱：" + safe(student.get("email")));
    }

    private Path resolveAvatarIfPresent(Long studentId) {
        Student student = studentMapper.selectById(studentId);
        if (student == null || !StringUtils.hasText(student.getAvatarPath())) return null;
        Path path = resolveStoredPath(student.getAvatarPath());
        return Files.exists(path) ? path : null;
    }

    private String academicYears(Map<String, Object> student) {
        Object enrollment = student.get("enrollmentYear");
        Object graduation = student.get("graduationYear");
        if (enrollment == null && graduation == null) return "";
        return safe(enrollment) + " - " + safe(graduation);
    }

    private void addTitle(XWPFDocument document, String text) {
        XWPFParagraph paragraph = document.createParagraph();
        paragraph.setAlignment(ParagraphAlignment.CENTER);
        paragraph.setSpacingAfter(180);
        XWPFRun run = paragraph.createRun();
        setRunStyle(run, "微软雅黑", 22, true, "17324D");
        run.setText(text);
    }

    private void addSection(XWPFDocument document, String title) {
        XWPFParagraph paragraph = document.createParagraph();
        paragraph.setSpacingBefore(180);
        paragraph.setSpacingAfter(80);
        XWPFRun run = paragraph.createRun();
        setRunStyle(run, "微软雅黑", 13, true, "1F5F8B");
        run.setText(title);
    }

    private void addText(XWPFDocument document, String text) {
        XWPFParagraph paragraph = document.createParagraph();
        paragraph.setSpacingAfter(70);
        XWPFRun run = paragraph.createRun();
        setRunStyle(run, "微软雅黑", 10, false, "26364A");
        run.setText(text);
    }

    private void addBullet(XWPFDocument document, String text) {
        XWPFParagraph paragraph = document.createParagraph();
        paragraph.setSpacingAfter(60);
        XWPFRun run = paragraph.createRun();
        setRunStyle(run, "微软雅黑", 10, false, "26364A");
        run.setText("• " + text);
    }

    private void addLabelValue(XWPFDocument document, String label, String value) {
        XWPFParagraph paragraph = document.createParagraph();
        paragraph.setSpacingAfter(55);
        XWPFRun labelRun = paragraph.createRun();
        setRunStyle(labelRun, "微软雅黑", 10, true, "52637A");
        labelRun.setText(label + "：");
        XWPFRun valueRun = paragraph.createRun();
        setRunStyle(valueRun, "微软雅黑", 10, false, "26364A");
        valueRun.setText(value);
    }

    private void setRunStyle(XWPFRun run, String font, int size, boolean bold, String color) {
        run.setFontFamily(font);
        run.setFontFamily(font, XWPFRun.FontCharRange.eastAsia);
        run.setFontSize(size);
        run.setBold(bold);
        run.setColor(color);
    }

    private void deleteAvatarFile(String oldPath, String newStoredName) {
        if (!StringUtils.hasText(oldPath)) return;
        try {
            Path oldFile = resolveStoredPath(oldPath);
            if (oldFile.getFileName().toString().equals(newStoredName)) return;
            Files.deleteIfExists(oldFile);
        } catch (Exception ignored) {
            // 旧头像清理失败不影响新头像保存。
        }
    }

    private Path resolveStoredPath(String relativePath) {
        Path root = Paths.get(System.getProperty("user.dir"), "upload-dir").toAbsolutePath().normalize();
        Path path = root.resolve(relativePath).normalize();
        if (!path.startsWith(root)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文件路径不合法");
        }
        return path;
    }

    private String extension(String filename) {
        if (!StringUtils.hasText(filename) || !filename.contains(".")) return "";
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> objectMap(Object value) {
        return value instanceof Map ? (Map<String, Object>) value : Map.of();
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> mapList(Object value) {
        return value instanceof List ? (List<Map<String, Object>>) value : List.of();
    }

    @SuppressWarnings("unchecked")
    private List<String> stringList(Object value) {
        return value instanceof List ? (List<String>) value : List.of();
    }

    private int valueAsInt(Object value) {
        if (value instanceof Number number) return number.intValue();
        try {
            return value == null ? 0 : Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private double valueAsDouble(Object value) {
        if (value instanceof Number number) return number.doubleValue();
        try {
            return value == null ? 0 : Double.parseDouble(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private String decimal(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    private String safe(Object value) {
        return value == null ? "" : String.valueOf(value);
    }
}
