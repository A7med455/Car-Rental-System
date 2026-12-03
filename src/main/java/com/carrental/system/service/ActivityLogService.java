package com.carrental.system.service;

import com.carrental.system.model.ActivityLog;
import com.carrental.system.repository.ActivityLogRepository;
import com.carrental.system.repository.EmployeeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

// Saves one line in the activity log, with the employee who did the action (FR 33)
@Service
public class ActivityLogService {

    @Autowired
    private ActivityLogRepository activityLogRepository;
    @Autowired
    private EmployeeRepository employeeRepository;

    public void log(Long employeeId, String action, String details) {
        ActivityLog log = new ActivityLog();
        log.setAction(action);
        log.setDetails(details);
        log.setTimestamp(LocalDateTime.now());
        if (employeeId != null) {
            employeeRepository.findById(employeeId).ifPresent(log::setEmployee);
        }
        activityLogRepository.save(log);
    }
}
