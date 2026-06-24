-- 用途：给当前本地数据库中的示例已归档学生补齐档案袋材料记录。
-- 说明：如果你的数据库已经创建过，修改 init.sql 不会自动生效，可以手动执行本脚本。
-- 注意：file_path 为示例路径，若要测试真实下载，请通过“上传材料”功能上传真实文件。

INSERT INTO archivematerials
(material_no, student_id, material_type, file_path, file_name, file_size, upload_user_id, review_status, precheck_flags, initial_review_user_id, initial_review_comment, initial_review_time, final_review_user_id, final_review_comment, final_review_time)
SELECT 'MAT-20210001-001', s.id, 'GRADUATION_FORM', './upload-dir/demo/20210001-graduation-form.pdf', '张三-毕业生登记表.pdf', 256000, 2, '已归档', 'READABLE,FORMAT_MATCH,SIZE_VALID', 3, '初审通过', NOW(), 4, '终审通过', NOW()
FROM students s
WHERE s.student_no = '20210001'
  AND NOT EXISTS (SELECT 1 FROM archivematerials m WHERE m.student_id = s.id AND m.material_type = 'GRADUATION_FORM');

INSERT INTO archivematerials
(material_no, student_id, material_type, file_path, file_name, file_size, upload_user_id, review_status, precheck_flags, initial_review_user_id, initial_review_comment, initial_review_time, final_review_user_id, final_review_comment, final_review_time)
SELECT 'MAT-20210001-002', s.id, 'PHYSICAL_EXAM', './upload-dir/demo/20210001-physical-exam.pdf', '张三-体检表.pdf', 180000, 2, '已归档', 'READABLE,FORMAT_MATCH,SIZE_VALID', 3, '初审通过', NOW(), 4, '终审通过', NOW()
FROM students s
WHERE s.student_no = '20210001'
  AND NOT EXISTS (SELECT 1 FROM archivematerials m WHERE m.student_id = s.id AND m.material_type = 'PHYSICAL_EXAM');

INSERT INTO archivematerials
(material_no, student_id, material_type, file_path, file_name, file_size, upload_user_id, review_status, precheck_flags, initial_review_user_id, initial_review_comment, initial_review_time, final_review_user_id, final_review_comment, final_review_time)
SELECT 'MAT-20210001-003', s.id, 'INTERNSHIP_REPORT', './upload-dir/demo/20210001-internship-report.pdf', '张三-实习报告.pdf', 512000, 2, '已归档', 'READABLE,FORMAT_MATCH,SIZE_VALID', 3, '初审通过', NOW(), 4, '终审通过', NOW()
FROM students s
WHERE s.student_no = '20210001'
  AND NOT EXISTS (SELECT 1 FROM archivematerials m WHERE m.student_id = s.id AND m.material_type = 'INTERNSHIP_REPORT');

INSERT INTO archivematerials
(material_no, student_id, material_type, file_path, file_name, file_size, upload_user_id, review_status, precheck_flags, initial_review_user_id, initial_review_comment, initial_review_time, final_review_user_id, final_review_comment, final_review_time)
SELECT 'MAT-20210005-001', s.id, 'GRADUATION_FORM', './upload-dir/demo/20210005-graduation-form.pdf', '孙七-毕业生登记表.pdf', 248000, 2, '已归档', 'READABLE,FORMAT_MATCH,SIZE_VALID', 3, '初审通过', NOW(), 4, '终审通过', NOW()
FROM students s
WHERE s.student_no = '20210005'
  AND NOT EXISTS (SELECT 1 FROM archivematerials m WHERE m.student_id = s.id AND m.material_type = 'GRADUATION_FORM');

INSERT INTO archivematerials
(material_no, student_id, material_type, file_path, file_name, file_size, upload_user_id, review_status, precheck_flags, initial_review_user_id, initial_review_comment, initial_review_time, final_review_user_id, final_review_comment, final_review_time)
SELECT 'MAT-20210005-002', s.id, 'PHYSICAL_EXAM', './upload-dir/demo/20210005-physical-exam.pdf', '孙七-体检表.pdf', 176000, 2, '已归档', 'READABLE,FORMAT_MATCH,SIZE_VALID', 3, '初审通过', NOW(), 4, '终审通过', NOW()
FROM students s
WHERE s.student_no = '20210005'
  AND NOT EXISTS (SELECT 1 FROM archivematerials m WHERE m.student_id = s.id AND m.material_type = 'PHYSICAL_EXAM');

INSERT INTO archivematerials
(material_no, student_id, material_type, file_path, file_name, file_size, upload_user_id, review_status, precheck_flags, initial_review_user_id, initial_review_comment, initial_review_time, final_review_user_id, final_review_comment, final_review_time)
SELECT 'MAT-20210005-003', s.id, 'INTERNSHIP_REPORT', './upload-dir/demo/20210005-internship-report.pdf', '孙七-实习报告.pdf', 488000, 2, '已归档', 'READABLE,FORMAT_MATCH,SIZE_VALID', 3, '初审通过', NOW(), 4, '终审通过', NOW()
FROM students s
WHERE s.student_no = '20210005'
  AND NOT EXISTS (SELECT 1 FROM archivematerials m WHERE m.student_id = s.id AND m.material_type = 'INTERNSHIP_REPORT');

UPDATE students s
SET archive_status = '已归档'
WHERE s.student_no IN ('20210001', '20210005');
