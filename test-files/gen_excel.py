import openpyxl, random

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

def gen_full_name(g):
    s = surnames[random.randint(0, len(surnames)-1)]
    pool = names_m if g == '男' else names_f
    return s + pool[random.randint(0, len(pool)-1)] + pool[random.randint(0, len(pool)-1)]

sno = 20210001
students = []
genders_pool = ['男'] * 55 + ['女'] * 45
random.shuffle(genders_pool)
for college, majors in colleges.items():
    for major, count in majors.items():
        for i in range(count):
            g = genders_pool[len(students)]
            cls_num = random.randint(1, 3)
            students.append({
                'student_no': str(sno), 'name': gen_full_name(g), 'gender': g,
                'college': college, 'major': major, 'class_name': major[:2] + '21' + str(cls_num).zfill(2),
                'enrollment_year': 2021, 'graduation_year': 2025,
                'phone': '138' + str(sno), 'email': 'stu' + str(sno) + '@university.edu.cn'
            })
            sno += 1

# Student Excel
wb = openpyxl.Workbook()
ws = wb.active
ws.title = '学生信息'
hdr = ['学号', '姓名', '性别', '学院', '专业', '班级', '入学年份', '毕业年份', '电话', '邮箱']
for col, h in enumerate(hdr, 1):
    ws.cell(row=1, column=col, value=h)
for row, s in enumerate(students, 2):
    vals = [s['student_no'], s['name'], s['gender'], s['college'], s['major'],
            s['class_name'], s['enrollment_year'], s['graduation_year'], s['phone'], s['email']]
    for col, v in enumerate(vals, 1):
        ws.cell(row=row, column=col, value=v)
wb.save(r'D:\文档\2026春\应用软件\测试文件\学生信息_100条.xlsx')

# Grade Excel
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

wb2 = openpyxl.Workbook()
ws2 = wb2.active
ws2.title = '成绩导入'
gh = ['学号', '课程名称', '课程代码', '课程性质', '成绩', '学分', '考试类型', '学年', '学期', '备注']
for col, h in enumerate(gh, 1):
    ws2.cell(row=1, column=col, value=h)
gc = 0
for s in students:
    cl = courses.get(s['college'], courses['文学院'])
    for ci, c in enumerate(cl):
        gc += 1
        rd = [s['student_no'], c[0], c[1], c[2], str(random.randint(60, 100)),
              c[3], '期末考试' if ci < len(cl)-1 else '考查', '2023-2024', str(random.choice([1, 2])), '']
        for col, v in enumerate(rd, 1):
            ws2.cell(row=gc+1, column=col, value=v)
wb2.save(r'D:\文档\2026春\应用软件\测试文件\成绩导入_583条.xlsx')

print('done: 100 students, ' + str(gc) + ' grades')
