package com.transplant.repository;

import com.transplant.model.Patient;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
public class PatientDao {
    private final DatabaseConnectionManager dbManager;

    public PatientDao() {
        this(DatabaseConnectionManager.getInstance());
    }

    @Autowired
    public PatientDao(DatabaseConnectionManager dbManager) {
        this.dbManager = dbManager;
    }

    public void insert(Patient patient) {
        String sql = "INSERT INTO patients (id, name, blood_type, region, required_organ_type, urgency_score, time_waiting_days, hospital_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = dbManager.getConnection();
            PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, patient.getId());
            pstmt.setString(2, patient.getName());
            pstmt.setString(3, patient.getBloodType());
            pstmt.setString(4, patient.getRegion());
            pstmt.setString(5, patient.getRequiredOrganType());
            pstmt.setInt(6, patient.getUrgencyScore());
            pstmt.setInt(7, patient.getTimeWaitingDays());
            pstmt.setString(8, patient.getHospitalId());
            
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error inserting patient: " + e.getMessage());
        }
    }

    public void update(Patient patient) {
        String sql = "UPDATE patients SET name = ?, blood_type = ?, region = ?, required_organ_type = ?, urgency_score = ?, time_waiting_days = ?, hospital_id = ? WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
            PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, patient.getName());
            pstmt.setString(2, patient.getBloodType());
            pstmt.setString(3, patient.getRegion());
            pstmt.setString(4, patient.getRequiredOrganType());
            pstmt.setInt(5, patient.getUrgencyScore());
            pstmt.setInt(6, patient.getTimeWaitingDays());
            pstmt.setString(7, patient.getHospitalId());
            pstmt.setString(8, patient.getId());
            
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error updating patient: " + e.getMessage());
        }
    }

    public void delete(String patientId) {
        String sql = "DELETE FROM patients WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
            PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, patientId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error deleting patient: " + e.getMessage());
        }
    }

    public List<Patient> findAll() {
        List<Patient> patients = new ArrayList<>();
        String sql = "SELECT * FROM patients";
        
        try (Connection conn = dbManager.getConnection();
            PreparedStatement pstmt = conn.prepareStatement(sql);
            ResultSet rs = pstmt.executeQuery()) {
            
            while (rs.next()) {
                Patient patient = new Patient(
                    rs.getString("id"),
                    rs.getString("name"),
                    rs.getString("blood_type"),
                    rs.getString("region"),
                    rs.getString("required_organ_type"),
                    rs.getInt("urgency_score"),
                    rs.getInt("time_waiting_days"),
                    rs.getString("hospital_id")
                );
                patients.add(patient);
            }
        } catch (SQLException e) {
            System.err.println("Error fetching patients: " + e.getMessage());
        }
        return patients;
    }
}
