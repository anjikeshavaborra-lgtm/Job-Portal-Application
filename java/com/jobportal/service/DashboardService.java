package com.jobportal.service;

import com.jobportal.model.AppUser;
import com.jobportal.model.ApplicationStatus;
import com.jobportal.repository.ApplicationRepository;
import com.jobportal.repository.JobRepository;
import com.jobportal.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class DashboardService {

    private final ApplicationRepository applicationRepository;
    private final JobRepository jobRepository;
    private final UserRepository userRepository;

    public DashboardService(ApplicationRepository applicationRepository,
                            JobRepository jobRepository,
                            UserRepository userRepository) {
        this.applicationRepository = applicationRepository;
        this.jobRepository = jobRepository;
        this.userRepository = userRepository;
    }

    public record StudentDashboardData(long totalApplications, long pendingCount, long shortlistedCount) {}

    public record EmployerDashboardData(long totalJobs, long totalApplications, long shortlistedCount) {}

    public record AdminDashboardData(long totalUsers, long totalJobs, long totalApplications) {}

    public StudentDashboardData getStudentDashboard(AppUser student) {
        long totalApplications = applicationRepository.countByStudent(student);
        long pendingCount = applicationRepository.countByStudentAndStatus(student, ApplicationStatus.PENDING);
        long shortlistedCount = applicationRepository.countByStudentAndStatus(student, ApplicationStatus.SHORTLISTED);
        return new StudentDashboardData(totalApplications, pendingCount, shortlistedCount);
    }

    public EmployerDashboardData getEmployerDashboard(AppUser employer) {
        long totalJobs = jobRepository.countByEmployer(employer);
        long totalApplications = applicationRepository.countByJobEmployer(employer);
        long shortlistedCount = applicationRepository.countByJobEmployerAndStatus(employer, ApplicationStatus.SHORTLISTED);
        return new EmployerDashboardData(totalJobs, totalApplications, shortlistedCount);
    }

    public AdminDashboardData getAdminDashboard() {
        long totalUsers = userRepository.count();
        long totalJobs = jobRepository.count();
        long totalApplications = applicationRepository.count();
        return new AdminDashboardData(totalUsers, totalJobs, totalApplications);
    }
}
