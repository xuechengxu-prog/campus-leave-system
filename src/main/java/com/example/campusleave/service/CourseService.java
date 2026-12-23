package com.example.campusleave.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.campusleave.common.ResultCode;
import com.example.campusleave.dto.response.CourseResponseDTO;
import com.example.campusleave.entity.ClassInfo;
import com.example.campusleave.entity.Course;
import com.example.campusleave.entity.User;
import com.example.campusleave.exception.BusinessException;
import com.example.campusleave.mapper.ClassInfoMapper;
import com.example.campusleave.mapper.CourseMapper;
import com.example.campusleave.mapper.UserMapper;
import jakarta.annotation.Resource;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CourseService {

    private static final Logger log = LoggerFactory.getLogger(CourseService.class);

    @Resource
    private CourseMapper courseMapper;
    @Resource
    private ClassInfoMapper classInfoMapper;
    @Resource
    private UserMapper userMapper;

    public ClassInfo currentClass(Long headTeacherId) {
        ClassInfo classInfo = classInfoMapper.selectOne(new LambdaQueryWrapper<ClassInfo>()
                .eq(ClassInfo::getHeadTeacherId, headTeacherId).last("limit 1"));
        if (classInfo == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "当前账号还没有绑定班级");
        }
        return classInfo;
    }

    public List<CourseResponseDTO> listByClass(Long classId) {
        return courseMapper.selectList(new LambdaQueryWrapper<Course>()
                        .eq(Course::getClassId, classId)
                        .orderByAsc(Course::getWeekday)
                        .orderByAsc(Course::getStartSection))
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    public List<CourseResponseDTO> listByTeacher(Long teacherId) {
        return courseMapper.selectList(new LambdaQueryWrapper<Course>()
                        .eq(Course::getTeacherId, teacherId)
                        .orderByAsc(Course::getWeekday)
                        .orderByAsc(Course::getStartSection))
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Transactional
    public void delete(Long id, Long headTeacherId) {
        Course course = courseMapper.selectById(id);
        if (course == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "课程不存在");
        }
        ClassInfo classInfo = currentClass(headTeacherId);
        if (!classInfo.getId().equals(course.getClassId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能删除本班课程");
        }
        courseMapper.deleteById(id);
    }

    /**
     * 导入课表。支持 CSV 与 Excel（xlsx/xls），列顺序：
     * 课程名称, 任课教师账号, 星期(1-7), 开始节次, 结束节次, 起始周, 结束周, 上课地点
     */
    @Transactional
    public Map<String, Object> importCourses(MultipartFile file, Long headTeacherId) {
        ClassInfo classInfo = currentClass(headTeacherId);
        List<List<String>> rows = readRows(file);
        int imported = 0;
        List<String> errors = new ArrayList<>();
        int rowIndex = 0;
        for (List<String> cells : rows) {
            rowIndex++;
            if (cells.isEmpty() || cells.stream().allMatch(c -> c == null || c.isBlank())) {
                continue;
            }
            String first = cell(cells, 0);
            if (rowIndex == 1 && (first.contains("课程") || first.equalsIgnoreCase("course"))) {
                continue;
            }
            try {
                if (!first.isBlank() && first.contains("课程")) {
                    continue;
                }
                String courseName = first;
                String teacherUsername = cell(cells, 1);
                if (courseName.isBlank() || teacherUsername.isBlank()) {
                    errors.add("第" + rowIndex + "行：课程名称或任课教师账号为空");
                    continue;
                }
                User teacher = userMapper.selectOne(new LambdaQueryWrapper<User>()
                        .eq(User::getUsername, teacherUsername).last("limit 1"));
                if (teacher == null) {
                    errors.add("第" + rowIndex + "行：任课教师账号 " + teacherUsername + " 不存在");
                    continue;
                }
                Course course = new Course();
                course.setClassId(classInfo.getId());
                course.setCourseName(courseName);
                course.setTeacherId(teacher.getId());
                course.setTeacherName(teacher.getRealName());
                course.setWeekday(parseInt(cell(cells, 2), 1, 7, "星期"));
                course.setStartSection(parseInt(cell(cells, 3), 1, 10, "开始节次"));
                course.setEndSection(parseInt(cell(cells, 4), 1, 10, "结束节次"));
                course.setStartWeek(parseInt(cell(cells, 5), 1, 20, "起始周"));
                course.setEndWeek(parseInt(cell(cells, 6), 1, 20, "结束周"));
                course.setLocation(cell(cells, 7));
                course.setCreateTime(LocalDateTime.now());
                courseMapper.insert(course);
                imported++;
            } catch (Exception e) {
                errors.add("第" + rowIndex + "行：" + e.getMessage());
            }
        }
        log.info("课表导入完成, classId={}, imported={}, errors={}", classInfo.getId(), imported, errors.size());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("imported", imported);
        result.put("errors", errors);
        result.put("className", classInfo.getClassName());
        return result;
    }

    private List<List<String>> readRows(MultipartFile file) {
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        try {
            if (name.endsWith(".xlsx") || name.endsWith(".xls")) {
                return readExcel(file);
            }
            return readCsv(file);
        } catch (Exception e) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "课表文件解析失败：" + e.getMessage());
        }
    }

    private List<List<String>> readExcel(MultipartFile file) throws Exception {
        List<List<String>> rows = new ArrayList<>();
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            for (Row row : sheet) {
                List<String> cells = new ArrayList<>();
                for (int i = 0; i < 8; i++) {
                    cells.add(readCell(row.getCell(i)));
                }
                rows.add(cells);
            }
        }
        return rows;
    }

    private String readCell(Cell cell) {
        if (cell == null) {
            return "";
        }
        return switch (cell.getCellType()) {
            case NUMERIC -> {
                double value = cell.getNumericCellValue();
                yield value == Math.floor(value) ? String.valueOf((long) value) : String.valueOf(value);
            }
            case STRING -> cell.getStringCellValue().trim();
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> "";
        };
    }

    private List<List<String>> readCsv(MultipartFile file) throws Exception {
        List<List<String>> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.isEmpty() && line.charAt(0) == '\uFEFF') {
                    line = line.substring(1);
                }
                String[] parts = line.split("[,，\\t]");
                List<String> cells = new ArrayList<>();
                for (String part : parts) {
                    cells.add(part.trim());
                }
                rows.add(cells);
            }
        }
        return rows;
    }

    private int parseInt(String value, int min, int max, String field) {
        try {
            int number = Integer.parseInt(value.trim());
            if (number < min || number > max) {
                throw new NumberFormatException();
            }
            return number;
        } catch (NumberFormatException e) {
            throw new BusinessException(ResultCode.PARAM_ERROR, field + "必须是 " + min + "-" + max + " 的数字");
        }
    }

    private String cell(List<String> cells, int index) {
        return index < cells.size() && cells.get(index) != null ? cells.get(index).trim() : "";
    }

    private CourseResponseDTO toDTO(Course course) {
        return CourseResponseDTO.builder()
                .id(course.getId())
                .courseName(course.getCourseName())
                .teacherId(course.getTeacherId())
                .teacherName(course.getTeacherName())
                .weekday(course.getWeekday())
                .startSection(course.getStartSection())
                .endSection(course.getEndSection())
                .startWeek(course.getStartWeek())
                .endWeek(course.getEndWeek())
                .location(course.getLocation())
                .build();
    }
}
