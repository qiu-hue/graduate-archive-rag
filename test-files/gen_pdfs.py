import json
import os
import random
import sys

from reportlab.lib import colors
from reportlab.lib.pagesizes import A4
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.cidfonts import UnicodeCIDFont
from reportlab.pdfgen import canvas


BASE_DIR = os.path.dirname(os.path.abspath(__file__))
DEFAULT_OUT = os.path.join(BASE_DIR, '档案材料', '示例PDF')
PROFILE_FILE = os.path.join(BASE_DIR, 'sample_student_profiles.json')
PAGE_WIDTH, PAGE_HEIGHT = A4
MARGIN = 48
CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2
FONT_NAME = 'STSong-Light'

pdfmetrics.registerFont(UnicodeCIDFont(FONT_NAME))


def load_students():
    if os.path.exists(PROFILE_FILE):
        with open(PROFILE_FILE, 'r', encoding='utf-8') as stream:
            students = json.load(stream)
        if students:
            return students

    # Fallback for a checkout without the generated profile file.
    colleges = {
        '计算机学院': {'软件工程': 15, '计算机科学与技术': 10, '人工智能': 8},
        '数学学院': {'应用数学': 8, '统计学': 5},
        '物理学院': {'物理学': 8, '光电信息': 5},
        '化学学院': {'化学': 8, '材料化学': 5},
        '文学院': {'汉语言文学': 15, '新闻学': 13},
    }
    surnames = '赵钱孙李周吴郑王冯陈褚卫蒋沈韩杨朱秦许何吕施张孔曹严华金魏陶姜'
    names_m = '伟强军建国志明文博海涛东旭鹏飞峰斌杰磊超辉'
    names_f = '芳敏静丽婷雪娟霞琳玲慧娜蓉萍红梅兰英华'
    genders = ['男'] * 55 + ['女'] * 45
    random.shuffle(genders)

    def make_name(gender):
        pool = names_m if gender == '男' else names_f
        return random.choice(surnames) + random.choice(pool) + random.choice(pool)

    students = []
    student_no = 20210001
    for college, majors in colleges.items():
        for major, count in majors.items():
            for _ in range(count):
                gender = genders[len(students)]
                class_no = random.randint(1, 3)
                students.append({
                    'student_no': str(student_no),
                    'name': make_name(gender),
                    'gender': gender,
                    'college': college,
                    'major': major,
                    'class_name': f'{major[:3]}21{class_no:02d}',
                    'enrollment_year': 2021,
                    'graduation_year': 2025,
                    'phone': f'138{student_no}',
                    'email': f'stu{student_no}@university.edu.cn',
                })
                student_no += 1
    return students


def text_width(text, font_size):
    return pdfmetrics.stringWidth(text, FONT_NAME, font_size)


def wrap_text(text, font_size, max_width):
    lines = []
    current = ''
    for char in text:
        candidate = current + char
        if current and text_width(candidate, font_size) > max_width:
            lines.append(current)
            current = char
        else:
            current = candidate
    if current:
        lines.append(current)
    return lines


def draw_centered(c, text, y, font_size=14):
    c.setFont(FONT_NAME, font_size)
    c.drawCentredString(PAGE_WIDTH / 2, y, text)


def draw_wrapped(c, text, x, y, max_width, font_size=11, leading=20):
    c.setFont(FONT_NAME, font_size)
    c.setFillColor(colors.HexColor('#222222'))
    for line in wrap_text(text, font_size, max_width):
        c.drawString(x, y, line)
        y -= leading
    return y


def draw_header(c, title):
    c.setFillColor(colors.HexColor('#17324d'))
    draw_centered(c, '华北科技大学', PAGE_HEIGHT - 54, 18)
    draw_centered(c, title, PAGE_HEIGHT - 86, 22)
    c.setStrokeColor(colors.HexColor('#17324d'))
    c.setLineWidth(1.4)
    c.line(MARGIN, PAGE_HEIGHT - 100, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 100)


def draw_info_table(c, top_y, items, columns=4, row_height=28):
    label_width = 50
    value_width = CONTENT_WIDTH / columns - label_width
    table_width = CONTENT_WIDTH
    left = MARGIN
    rows = (len(items) + columns - 1) // columns

    for row in range(rows):
        y = top_y - row * row_height
        for column in range(columns):
            index = row * columns + column
            x = left + column * (label_width + value_width)
            if index < len(items):
                label, value = items[index]
                c.setFillColor(colors.HexColor('#eef3f7'))
                c.rect(x, y - row_height, label_width, row_height, fill=1, stroke=0)
                c.setFillColor(colors.white)
                c.rect(x + label_width, y - row_height, value_width, row_height, fill=1, stroke=0)
                c.setStrokeColor(colors.HexColor('#9aa8b5'))
                c.rect(x, y - row_height, label_width + value_width, row_height, fill=0, stroke=1)
                c.setFillColor(colors.HexColor('#435364'))
                c.setFont(FONT_NAME, 10)
                c.drawCentredString(x + label_width / 2, y - row_height + 9, label)
                c.setFillColor(colors.HexColor('#111111'))
                value_text = str(value)
                value_font_size = 10
                while (
                    value_font_size > 8
                    and text_width(value_text, value_font_size) > value_width - 16
                ):
                    value_font_size -= 0.5
                c.setFont(FONT_NAME, value_font_size)
                c.drawString(x + label_width + 8, y - row_height + 9, value_text)
            else:
                c.setStrokeColor(colors.HexColor('#9aa8b5'))
                c.rect(x, y - row_height, label_width + value_width, row_height, fill=0, stroke=1)

    return top_y - rows * row_height


def draw_section_title(c, y, title):
    c.setFillColor(colors.HexColor('#dfeaf2'))
    c.rect(MARGIN, y - 24, CONTENT_WIDTH, 24, fill=1, stroke=0)
    c.setFillColor(colors.HexColor('#17324d'))
    c.setFont(FONT_NAME, 12)
    c.drawString(MARGIN + 10, y - 17, title)
    return y - 32


def draw_ruled_lines(c, top_y, count, gap=24):
    c.setStrokeColor(colors.HexColor('#b5c0ca'))
    c.setLineWidth(0.6)
    y = top_y
    for _ in range(count):
        c.line(MARGIN, y, PAGE_WIDTH - MARGIN, y)
        y -= gap
    return y


def draw_paragraph_section(c, y, title, text):
    y = draw_section_title(c, y, title)
    y = draw_wrapped(c, text, MARGIN + 4, y, CONTENT_WIDTH - 8) - 6
    return draw_ruled_lines(c, y, 3, 22)


def draw_page_footer(c, student_no, material_title):
    c.setFillColor(colors.HexColor('#6b7885'))
    c.setFont(FONT_NAME, 8)
    c.drawString(MARGIN, 28, f'学号：{student_no}')
    c.drawRightString(PAGE_WIDTH - MARGIN, 28, f'{material_title} - 第 1 页 / 共 1 页')


def make_registration_form(path, student):
    c = canvas.Canvas(path, pagesize=A4)
    draw_header(c, '毕业生登记表')
    info = [
        ('姓名', student['name']),
        ('性别', student['gender']),
        ('学号', student['student_no']),
        ('班级', student['class_name']),
        ('学院', student['college']),
        ('专业', student['major']),
        ('入学时间', f'{student["enrollment_year"]}年9月'),
        ('毕业时间', f'{student["graduation_year"]}年6月'),
    ]
    y = draw_info_table(c, PAGE_HEIGHT - 118, info) - 8

    y = draw_section_title(c, y, '主要学习经历')
    c.setFont(FONT_NAME, 10)
    c.setFillColor(colors.HexColor('#111111'))
    experiences = [
        (
            f'{student["enrollment_year"]}.09 - {student["graduation_year"]}.06',
            '华北科技大学',
            student['major'],
            '本科',
        ),
        ('2018.09 - 2021.06', '所在中学', '高中阶段', '学生'),
    ]
    row_height = 25
    widths = [130, 150, 130, 85]
    for row in range(3):
        row_y = y - row * row_height
        x = MARGIN
        values = experiences[row] if row < len(experiences) else ('', '', '', '')
        for width, value in zip(widths, values):
            c.setStrokeColor(colors.HexColor('#9aa8b5'))
            c.rect(x, row_y - row_height, width, row_height, fill=0, stroke=1)
            c.drawCentredString(x + width / 2, row_y - row_height + 8, value)
            x += width
    y -= 3 * row_height + 10

    y = draw_section_title(c, y, '毕业鉴定')
    summary = (
        f'该生在校期间学习态度端正，能够自觉遵守学校各项规章制度，'
        f'完成{student["major"]}专业培养计划规定的全部课程，具备良好的专业基础和实践能力。'
    )
    y = draw_wrapped(c, summary, MARGIN + 4, y, CONTENT_WIDTH - 8, 11, 20) - 4
    y = draw_ruled_lines(c, y, 4, 23)
    c.setFont(FONT_NAME, 10)
    c.drawString(MARGIN + 4, y - 4, '学生签名：____________________')
    c.drawRightString(PAGE_WIDTH - MARGIN - 4, y - 4, f'填表日期：{student["graduation_year"]}年6月')
    draw_page_footer(c, student['student_no'], '毕业生登记表')
    c.save()


def make_physical_exam(path, student):
    c = canvas.Canvas(path, pagesize=A4)
    draw_header(c, '毕业生体检表')
    info = [
        ('姓名', student['name']),
        ('性别', student['gender']),
        ('学号', student['student_no']),
        ('年龄', '22'),
        ('学院', student['college']),
        ('专业', student['major']),
        ('班级', student['class_name']),
        ('联系电话', student['phone']),
    ]
    y = draw_info_table(c, PAGE_HEIGHT - 118, info) - 8

    y = draw_section_title(c, y, '体检项目')
    tail = int(student['student_no'][-2:])
    exam_items = [
        ('身高', f'{165 + tail % 12} cm'),
        ('体重', f'{55 + tail % 18} kg'),
        ('视力', '左 4.9 / 右 4.9'),
        ('色觉', '正常'),
        ('血压', f'{108 + tail % 12}/{70 + tail % 8} 毫米汞柱'),
        ('心率', f'{68 + tail % 10} 次/分'),
        ('内科', '未见明显异常'),
        ('外科', '未见明显异常'),
        ('五官科', '未见明显异常'),
        ('胸部X线', '未见明显异常'),
    ]
    c.setFont(FONT_NAME, 10)
    c.setFillColor(colors.HexColor('#111111'))
    row_height = 29
    for row in range(5):
        row_y = y - row * row_height
        pair = exam_items[row * 2:row * 2 + 2]
        for column, (label, value) in enumerate(pair):
            x = MARGIN + column * CONTENT_WIDTH / 2
            cell_width = CONTENT_WIDTH / 2
            c.setFillColor(colors.HexColor('#eef3f7'))
            c.rect(x, row_y - row_height, 80, row_height, fill=1, stroke=0)
            c.setFillColor(colors.white)
            c.rect(x + 80, row_y - row_height, cell_width - 80, row_height, fill=1, stroke=0)
            c.setStrokeColor(colors.HexColor('#9aa8b5'))
            c.rect(x, row_y - row_height, cell_width, row_height, fill=0, stroke=1)
            c.setFillColor(colors.HexColor('#435364'))
            c.drawCentredString(x + 40, row_y - row_height + 9, label)
            c.setFillColor(colors.HexColor('#111111'))
            c.drawString(x + 88, row_y - row_height + 9, value)
    y -= 5 * row_height + 10

    y = draw_section_title(c, y, '体检结论')
    y = draw_wrapped(
        c,
        '经内科、外科、五官科及胸部X线等检查，各科检查未见明显异常，体检合格。',
        MARGIN + 4,
        y,
        CONTENT_WIDTH - 8,
        11,
        20,
    ) - 12
    c.setFont(FONT_NAME, 10)
    c.drawString(MARGIN + 4, y, '体检医院（盖章）：____________________')
    c.drawRightString(PAGE_WIDTH - MARGIN - 4, y, f'日期：{student["graduation_year"]}年5月20日')
    draw_page_footer(c, student['student_no'], '毕业生体检表')
    c.save()


def make_internship_report(path, student):
    c = canvas.Canvas(path, pagesize=A4)
    draw_header(c, '毕业实习报告')
    info = [
        ('姓名', student['name']),
        ('学号', student['student_no']),
        ('学院', student['college']),
        ('专业', student['major']),
        ('班级', student['class_name']),
        ('实习单位', '校企合作实训基地'),
        ('实习时间', '2024年9月2日 - 2024年11月29日'),
        ('指导教师', '校内外指导教师'),
    ]
    y = draw_info_table(c, PAGE_HEIGHT - 118, info, columns=2) - 10

    y = draw_paragraph_section(
        c,
        y,
        '实习目的',
        f'结合{student["major"]}专业培养要求，通过岗位实践熟悉业务流程、技术规范和团队协作方式，提升分析问题与解决问题的能力。',
    )
    y = draw_paragraph_section(
        c,
        y,
        '实习内容',
        '参与实际项目的需求分析、资料整理、功能测试和过程记录，在指导教师安排下完成岗位任务，并按要求整理实习日志和阶段成果。',
    )
    y = draw_paragraph_section(
        c,
        y,
        '实习总结',
        '通过本次实习进一步巩固了专业理论知识，增强了工程规范和沟通协作意识，为毕业后从事相关工作积累了实践经验。',
    )
    c.setFont(FONT_NAME, 10)
    c.drawString(MARGIN + 4, y - 2, '学生签名：____________________')
    c.drawRightString(PAGE_WIDTH - MARGIN - 4, y - 2, f'日期：{student["graduation_year"]}年12月')
    draw_page_footer(c, student['student_no'], '毕业实习报告')
    c.save()


def main():
    out = os.path.abspath(sys.argv[1]) if len(sys.argv) > 1 else DEFAULT_OUT
    os.makedirs(out, exist_ok=True)
    students = load_students()
    builders = {
        '登记表': make_registration_form,
        '体检表': make_physical_exam,
        '实习报告': make_internship_report,
    }

    for student in students:
        for prefix, builder in builders.items():
            builder(os.path.join(out, f'{prefix}_{student["student_no"]}.pdf'), student)

    print(f'Generated {len(students) * len(builders)} PDF files in {out}')


if __name__ == '__main__':
    main()
