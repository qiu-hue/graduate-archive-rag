import random, json

# ── 配置 ──
colleges = {
    '计算机学院': {'软件工程': 15, '计算机科学与技术': 10, '人工智能': 8},
    '数学学院':   {'应用数学': 8, '统计学': 5},
    '物理学院':   {'物理学': 8, '光电信息': 5},
    '化学学院':   {'化学': 8, '材料化学': 5},
    '文学院':     {'汉语言文学': 15, '新闻学': 13}
}

surnames = '赵钱孙李周吴郑王冯陈褚卫蒋沈韩杨朱秦尤许何吕施张孔曹严华金魏陶姜戚谢邹喻柏水窦章云苏潘葛奚范彭郎鲁韦昌马苗凤花方俞任袁柳酆鲍史唐费廉岑薛雷贺倪汤滕殷罗毕郝邬安常乐于时傅皮下齐康伍余元卜顾孟平黄和穆萧尹姚邵湛汪祁毛禹狄米贝明臧计伏成戴谈宋茅庞熊纪舒屈项祝董梁杜阮蓝闵席季麻强贾路娄危江童颜郭梅盛林刁钟徐邱骆高夏蔡田樊胡凌霍虞万支柯昝管卢莫经房裘缪干解应宗丁宣贲邓郁单杭洪包诸左石崔吉钮龚'
names_m = '伟强军建国志明文博海涛东旭鹏飞峰斌杰磊超军辉'
names_f = '芳敏静丽婷雪娟霞琳玲慧娜蓉萍红梅兰英华'
genders = ['男'] * 55 + ['女'] * 45

def gen_name(g):
    s = surnames[random.randint(0, len(surnames)-1)]
    pool = names_m if g == '男' else names_f
    return s + pool[random.randint(0, len(pool)-1)] + pool[random.randint(0, len(pool)-1)]

# ── 生成学生 ──
sno = 20210001
students = []
for college, majors in colleges.items():
    for major, count in majors.items():
        for _ in range(count):
            g = genders[len(students)]
            cls_num = random.randint(1, 3)
            students.append({
                'student_no': str(sno),
                'name': gen_name(g),
                'gender': g,
                'college': college,
                'major': major,
                'class_name': f'{major[:2]}21{cls_num:02d}',
                'enrollment_year': 2021,
                'graduation_year': 2025,
                'phone': f'138{sno}',
                'email': f'stu{sno}@university.edu.cn',
                'archive_status': '未归档',
                'status': '正常'
            })
            sno += 1

# 随机标记 30 人为已归档
archived = random.sample(range(100), 30)
for i in archived:
    students[i]['archive_status'] = '已归档'

# 随机标记 3 人为已离校, 2 人已删除
for i in random.sample(range(100), 3):
    students[i]['status'] = '已离校'
for i in random.sample([j for j in range(100) if students[j]['status'] == '正常'], 2):
    students[i]['status'] = '已删除'

# ── 生成材料 ──
material_types = ['GRADUATION_FORM', 'PHYSICAL_EXAM', 'INTERNSHIP_REPORT', 'REWARD_CERT', 'OTHER']
type_labels = {'GRADUATION_FORM': '毕业生登记表', 'PHYSICAL_EXAM': '体检表', 'INTERNSHIP_REPORT': '实习报告', 'REWARD_CERT': '奖励证书', 'OTHER': '其他材料'}
extensions = ['pdf', 'jpg', 'png']

materials = []
mat_no = 1
for s in students:
    if s['status'] == '已删除':
        continue
    # 必需材料：至少给三种中的两种
    for mt in ['GRADUATION_FORM', 'PHYSICAL_EXAM', 'INTERNSHIP_REPORT']:
        if random.random() < 0.7:
            ext = random.choice(extensions)
            materials.append({
                'material_no': f'MAT-{s["college"][:2]}-{s["student_no"]}-{mat_no:03d}',
                'student_no': s['student_no'],
                'material_type': mt,
                'file_name': f'{type_labels[mt]}_{s["name"]}.{ext}',
                'file_size': random.randint(500000, 5000000),
                'review_status': '已归档' if s['archive_status'] == '已归档' and random.random() < 0.9 else random.choice(['待审核', '初审通过', '已退回']),
                'upload_user_id': 2  # counselor1
            })
            mat_no += 1
    # 可选材料
    if random.random() < 0.3:
        mt = random.choice(['REWARD_CERT', 'OTHER'])
        ext = random.choice(extensions)
        materials.append({
            'material_no': f'MAT-{s["college"][:2]}-{s["student_no"]}-{mat_no:03d}',
            'student_no': s['student_no'],
            'material_type': mt,
            'file_name': f'{type_labels[mt]}_{s["name"]}.{ext}',
            'file_size': random.randint(100000, 2000000),
            'review_status': '待审核',
            'upload_user_id': 2
        })
        mat_no += 1

# ── 生成成绩 ──
courses = {
    '计算机学院': [('数据结构', 'CS301', '必修', 4), ('操作系统', 'CS302', '必修', 3.5), ('计算机网络', 'CS303', '必修', 3),
                ('数据库原理', 'CS304', '必修', 3), ('编译原理', 'CS305', '必修', 3), ('离散数学', 'CS201', '必修', 4),
                ('大学英语(三)', 'EN203', '必修', 2), ('高等数学(上)', 'MATH101', '必修', 5)],
    '数学学院':   [('高等代数', 'MATH201', '必修', 5), ('数学分析', 'MATH202', '必修', 5), ('概率论', 'MATH301', '必修', 3),
                ('统计学原理', 'STAT201', '必修', 3), ('大学英语(三)', 'EN203', '必修', 2)],
    '物理学院':   [('力学', 'PHY201', '必修', 4), ('热学', 'PHY202', '必修', 4), ('电磁学', 'PHY301', '必修', 4),
                ('光学', 'PHY302', '必修', 3), ('高等数学(上)', 'MATH101', '必修', 5)],
    '化学学院':   [('有机化学', 'CHEM201', '必修', 4), ('无机化学', 'CHEM101', '必修', 4), ('分析化学', 'CHEM301', '必修', 3),
                ('物理化学', 'CHEM302', '必修', 3), ('高等数学(上)', 'MATH101', '必修', 5)],
    '文学院':     [('古代文学', 'LIT201', '必修', 3), ('现代文学', 'LIT202', '必修', 3), ('语言学概论', 'LIT301', '必修', 3),
                ('写作学', 'LIT302', '必修', 2), ('大学英语(三)', 'EN203', '必修', 2)]
}

grades = []
for s in students:
    if s['status'] == '已删除':
        continue
    course_list = courses.get(s['college'], courses['文学院'])
    for ci, c in enumerate(course_list):
        score_val = random.randint(60, 100)
        grades.append({
            'student_no': s['student_no'],
            'course_name': c[0],
            'course_code': c[1],
            'course_nature': c[2],
            'score': str(score_val),
            'credit': c[3],
            'exam_type': '期末考试' if ci < len(course_list) - 1 else '考查',
            'academic_year': '2023-2024',
            'term': str(random.choice([1, 2])),
            'semester': f'2023-2024-{random.choice([1, 2])}'
        })

# ── 生成奖惩 ──
awards = ['优秀学生奖学金', '三好学生', '优秀学生干部', '国家励志奖学金', 'ACM程序设计大赛', '数学建模竞赛', '物理竞赛', '英语演讲比赛', '优秀毕业论文', '社会实践先进个人']
levels = ['校级', '校级', '校级', '省级', '省级', '国家级']
punishments = ['警告处分', '严重警告处分', '记过处分', '宿舍违规警告']

rewards = []
for s in students:
    if s['status'] == '已删除':
        continue
    r = random.random()
    if r < 0.15:
        # 奖励
        rewards.append({
            'student_no': s['student_no'],
            'type': '奖励',
            'name': random.choice(awards),
            'level': random.choice(levels),
            'issuing_unit': f'{s["college"]}学工办',
            'issue_date': f'2024-{random.randint(1,12):02d}-{random.randint(1,28):02d}'
        })
        if random.random() < 0.3:
            rewards.append({
                'student_no': s['student_no'],
                'type': '奖励',
                'name': random.choice(awards),
                'level': random.choice(levels),
                'issuing_unit': f'{s["college"]}学工办',
                'issue_date': f'2024-{random.randint(1,12):02d}-{random.randint(1,28):02d}'
            })
    elif r < 0.18:
        # 处分
        rewards.append({
            'student_no': s['student_no'],
            'type': '处分',
            'name': random.choice(punishments),
            'level': random.choice(['警告', '严重警告', '记过']),
            'issuing_unit': f'{s["college"]}学工办',
            'issue_date': f'2023-{random.randint(1,12):02d}-{random.randint(1,28):02d}'
        })

# ── 生成转递记录 ──
units = ['XX科技有限公司', 'YY市教育局', 'ZZ县人社局', 'AA省档案馆', 'BB市人才市场', 'CC集团人力资源部',
         'DD银行人事部', 'EE区教育局', 'FF省公务员局', 'GG市就业服务中心']
transfers = []
for s in students:
    if s['archive_status'] == '已归档' and random.random() < 0.3:
        u = random.choice(units)
        transfers.append({
            'student_no': s['student_no'],
            'transfer_no': f'TF-2026{random.randint(1000,9999)}-{len(transfers)+1:03d}',
            'applicant_id': 5,  # student1
            'receiver_unit': u,
            'receiver_address': f'{random.choice(["北京市","上海市","广州市","成都市","武汉市"])}{random.choice(["海淀区","浦东新区","天河区","锦江区","洪山区"])}',
            'receiver_contact': random.choice(['王经理', '赵主任', '钱科长', '孙主管']),
            'receiver_phone': f'139{random.randint(10000000,99999999)}',
            'status': random.choice(['待审核', '审核通过', '已寄出', '已签收']),
            'express_company': random.choice(['顺丰速运', 'EMS', '圆通快递', '中通快递', '']),
            'express_no': f'{random.choice(["SF","EMS","YT","ZT"])}{random.randint(1000000000,9999999999)}',
            'ship_date': f'2026-{random.randint(3,5):02d}-{random.randint(1,28):02d}',
        })

# ═══════════════════════════════════════════
# 输出 SQL
# ═══════════════════════════════════════════

def esc(v):
    if v is None: return 'NULL'
    return "'" + str(v).replace("'", "\\'") + "'"

sql_lines = []
sql_lines.append("USE graduate_archive;")
sql_lines.append("")

# 清空（保留预设用户）
sql_lines.append("DELETE FROM transferrecords;")
sql_lines.append("DELETE FROM rewards_punishments;")
sql_lines.append("DELETE FROM grades;")
sql_lines.append("DELETE FROM archivematerials;")
sql_lines.append("DELETE FROM students WHERE id > 0;")
sql_lines.append("ALTER TABLE students AUTO_INCREMENT = 1;")
sql_lines.append("")

# Students
sql_lines.append("-- ===== 100 学生 =====")
for s in students:
    sql_lines.append(f"INSERT INTO students (student_no, name, gender, college, major, class_name, enrollment_year, graduation_year, phone, email, archive_status, status) VALUES ({esc(s['student_no'])}, {esc(s['name'])}, {esc(s['gender'])}, {esc(s['college'])}, {esc(s['major'])}, {esc(s['class_name'])}, {s['enrollment_year']}, {s['graduation_year']}, {esc(s['phone'])}, {esc(s['email'])}, {esc(s['archive_status'])}, {esc(s['status'])});")

sql_lines.append("")
sql_lines.append("-- ===== 材料 =====")
for m in materials:
    sql_lines.append(f"INSERT INTO archivematerials (material_no, student_id, material_type, file_name, file_size, upload_user_id, review_status) SELECT {esc(m['material_no'])}, id, {esc(m['material_type'])}, {esc(m['file_name'])}, {m['file_size']}, {m['upload_user_id']}, {esc(m['review_status'])} FROM students WHERE student_no = {esc(m['student_no'])};")

sql_lines.append("")
sql_lines.append("-- ===== 成绩 =====")
for g in grades:
    sql_lines.append(f"INSERT INTO grades (student_id, course_name, course_code, course_nature, score, credit, exam_type, academic_year, term, semester) SELECT id, {esc(g['course_name'])}, {esc(g['course_code'])}, {esc(g['course_nature'])}, {esc(g['score'])}, {g['credit']}, {esc(g['exam_type'])}, {esc(g['academic_year'])}, {esc(g['term'])}, {esc(g['semester'])} FROM students WHERE student_no = {esc(g['student_no'])};")

sql_lines.append("")
sql_lines.append("-- ===== 奖惩 =====")
for rw in rewards:
    sql_lines.append(f"INSERT INTO rewards_punishments (student_id, type, name, level, issuing_unit, issue_date) SELECT id, {esc(rw['type'])}, {esc(rw['name'])}, {esc(rw['level'])}, {esc(rw['issuing_unit'])}, {esc(rw['issue_date'])} FROM students WHERE student_no = {esc(rw['student_no'])};")

sql_lines.append("")
sql_lines.append("-- ===== 转递 =====")
for t in transfers:
    sql_lines.append(f"INSERT INTO transferrecords (transfer_no, student_id, applicant_id, receiver_unit, receiver_address, receiver_contact, receiver_phone, status, express_company, express_no, ship_date) SELECT {esc(t['transfer_no'])}, id, {t['applicant_id']}, {esc(t['receiver_unit'])}, {esc(t['receiver_address'])}, {esc(t['receiver_contact'])}, {esc(t['receiver_phone'])}, {esc(t['status'])}, {esc(t['express_company'])}, {esc(t['express_no'])}, {esc(t['ship_date'])} FROM students WHERE student_no = {esc(t['student_no'])};")

sql_lines.append("")
sql_lines.append("-- 更新材料审核人和审核时间")
sql_lines.append("UPDATE archivematerials SET initial_review_user_id = 3, initial_review_time = NOW() WHERE review_status IN ('初审通过', '已归档');")
sql_lines.append("UPDATE archivematerials SET final_review_user_id = 4, final_review_time = NOW() WHERE review_status = '已归档';")
sql_lines.append("")
sql_lines.append("-- 更新 student1 关联的学生ID")
sql_lines.append("UPDATE users SET student_id = (SELECT id FROM students WHERE student_no = '20210005') WHERE username = 'student1';")
sql_lines.append("")
sql_lines.append("-- 统计")
sql_lines.append(f"SELECT '学生' AS 类型, COUNT(*) AS 数量 FROM students;")
sql_lines.append(f"SELECT '材料' AS 类型, COUNT(*) AS 数量 FROM archivematerials;")
sql_lines.append(f"SELECT '成绩' AS 类型, COUNT(*) AS 数量 FROM grades;")
sql_lines.append(f"SELECT '奖惩' AS 类型, COUNT(*) AS 数量 FROM rewards_punishments;")
sql_lines.append(f"SELECT '转递' AS 类型, COUNT(*) AS 数量 FROM transferrecords;")

with open(r'D:\文档\2026春\应用软件\测试文件\test_data.sql', 'w', encoding='utf-8') as f:
    f.write('\n'.join(sql_lines))

# 输出统计
print(f"=== 测试数据生成完毕 ===")
print(f"学生: {len(students)} 人")
print(f"  - 已归档: {sum(1 for s in students if s['archive_status']=='已归档')} 人")
print(f"  - 已离校: {sum(1 for s in students if s['status']=='已离校')} 人")
print(f"  - 已删除: {sum(1 for s in students if s['status']=='已删除')} 人")
print(f"材料: {len(materials)} 条")
print(f"成绩: {len(grades)} 条")
print(f"奖惩: {len(rewards)} 条")
print(f"转递: {len(transfers)} 条")
print(f"SQL 文件: D:\\文档\\2026春\\应用软件\\测试文件\\test_data.sql")
