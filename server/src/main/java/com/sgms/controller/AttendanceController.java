package com.sgms.controller;

import com.sgms.common.Result;
import com.sgms.pojo.Attendance;
import com.sgms.service.AttendanceService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/attendance")
@Validated
public class AttendanceController {

    @Autowired
    private AttendanceService attendanceService;

    @GetMapping("/page")
    public Result page(@RequestParam(defaultValue = "1") Integer page,
                       @RequestParam(defaultValue = "10") Integer pageSize,
                       String name) {
        return attendanceService.page(page, pageSize, name);
    }

    @PostMapping
    public Result add(@Valid @RequestBody Attendance attendance) {
        return attendanceService.add(attendance);
    }

    @PutMapping
    public Result update(@Valid @RequestBody Attendance attendance) {
        attendanceService.updateById(attendance);
        return Result.success();
    }

    @DeleteMapping("/{ids}")
    public Result delete(@PathVariable List<Long> ids) {
        attendanceService.removeByIds(ids);
        return Result.success();
    }
}
