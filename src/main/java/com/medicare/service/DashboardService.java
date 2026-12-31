package com.medicare.service;

import com.medicare.dao.AppointmentDAO;
import com.medicare.dao.BillDAO;
import com.medicare.dao.DoctorDAO;
import com.medicare.dao.PatientDAO;
import com.medicare.exception.MedicareException;
import com.medicare.model.Appointment;
import com.medicare.model.enums.AppointmentStatus;
import com.medicare.security.AuthorizationGuard;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Aggregates KPI metrics and statistics for role dashboards.
 */
public class DashboardService {

    private final PatientDAO patientDAO = new PatientDAO();
    private final DoctorDAO doctorDAO = new DoctorDAO();
    private final AppointmentDAO appointmentDAO = new AppointmentDAO();
    private final BillDAO billDAO = new BillDAO();

    public record DashboardSummary(
            int totalPatients,
            int totalDoctors,
            int todayAppointments,
            int pendingAppointments,
            int completedAppointments,
            int confirmedAppointments,
            int cancelledAppointments,
            BigDecimal totalRevenue,
            Map<AppointmentStatus, Integer> statusStats,
            Map<String, Integer> departmentStats,
            List<Appointment> todaySchedule
    ) {}

    public DashboardSummary loadSystemSummary() throws MedicareException {
        AuthorizationGuard.requireAuthenticated();

        int patients = patientDAO.countTotalPatients();
        int doctors = doctorDAO.countTotalDoctors();
        int today = appointmentDAO.countTodayAppointments();
        Map<AppointmentStatus, Integer> statusMap = appointmentDAO.getStatusStatistics();
        Map<String, Integer> deptMap = appointmentDAO.getSpecializationStatistics();
        BigDecimal revenue = billDAO.getTotalCollectedRevenue();
        List<Appointment> todayList = appointmentDAO.findByDate(LocalDate.now());

        return new DashboardSummary(
                patients,
                doctors,
                today,
                statusMap.getOrDefault(AppointmentStatus.PENDING, 0),
                statusMap.getOrDefault(AppointmentStatus.COMPLETED, 0),
                statusMap.getOrDefault(AppointmentStatus.CONFIRMED, 0),
                statusMap.getOrDefault(AppointmentStatus.CANCELLED, 0),
                revenue,
                statusMap,
                deptMap,
                todayList
        );
    }
}
