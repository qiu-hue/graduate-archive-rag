import os

out = r'D:\文档\2026春\应用软件\测试文件\档案材料\示例PDF'
os.makedirs(out, exist_ok=True)

def make_pdf(path):
    content = b'%PDF-1.4\n1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj\n2 0 obj<</Type/Pages/Kids[3 0 R]/Count 1>>endobj\n3 0 obj<</Type/Page/MediaBox[0 0 612 792]/Parent 2 0 R/Contents 4 0 R>>endobj\n4 0 obj<</Length 0>>stream\nendstream\nendobj\nxref\n0 5\n0000000000 65535 f\n0000000009 00000 n\n0000000058 00000 n\n0000000115 00000 n\n0000000216 00000 n\ntrailer<</Size 5/Root 1 0 R>>\nstartxref\n246\n%%EOF'
    with open(path, 'wb') as f:
        f.write(content)

# Student data (reuse from gen_excel logic)
colleges = {
    '计算机学院': {'软件工程': 15, '计算机科学与技术': 10, '人工智能': 8},
    '数学学院':   {'应用数学': 8, '统计学': 5},
    '物理学院':   {'物理学': 8, '光电信息': 5},
    '化学学院':   {'化学': 8, '材料化学': 5},
    '文学院':     {'汉语言文学': 15, '新闻学': 13}
}

import random
surnames = '赵钱孙李周吴郑王冯陈褚卫蒋沈韩杨朱秦尤许何吕施张孔曹严华金魏陶姜戚谢邹喻柏水窦章云苏潘葛奚范彭郎鲁韦昌马苗凤花方俞任袁柳酆鲍史唐费廉岑薛雷贺倪汤滕殷罗毕郝邬安常乐于时傅皮下齐康伍余元卜顾孟平黄和穆萧尹姚邵湛汪祁毛禹狄米贝明臧计伏成戴谈宋茅庞熊纪舒屈项祝董梁杜阮蓝闵席季麻强贾路娄危江童颜郭梅盛林刁钟徐邱骆高夏蔡田樊胡凌霍虞万支柯昝管卢莫经房裘缪干解应宗丁宣贲邓郁单杭洪包诸左石崔吉钮龚'
names_m = '伟强军建国志明文博海涛东旭鹏飞峰斌杰磊超军辉'
names_f = '芳敏静丽婷雪娟霞琳玲慧娜蓉萍红梅兰英华'

def gen_name(g):
    s = surnames[random.randint(0, len(surnames)-1)]
    pool = names_m if g == '男' else names_f
    return s + pool[random.randint(0, len(pool)-1)] + pool[random.randint(0, len(pool)-1)]

# Generate 100 students with the same logic
sno = 20210001
students = []
genders_pool = ['男'] * 55 + ['女'] * 45
random.shuffle(genders_pool)
for college, majors in colleges.items():
    for major, count in majors.items():
        for _ in range(count):
            g = genders_pool[len(students)]
            students.append({'student_no': str(sno), 'name': gen_name(g), 'college': college, 'major': major})
            sno += 1

# Generate PDFs per student: 毕业生登记表, 体检表, 实习报告
material_types = ['dengjibiao', 'tijianbiao', 'shixibaogao']

for s in students:
    for mt in material_types:
        fname = f'{mt}_{s["student_no"]}.pdf'
        make_pdf(os.path.join(out, fname))

print(f'Generated {len(students) * 3} PDF files in {out}')
