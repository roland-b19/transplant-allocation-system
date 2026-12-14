package com.transplant.repository;

import com.transplant.model.Hospital;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
public class HospitalDao {
    private final DatabaseConnectionManager dbManager;

    public HospitalDao() {
        this(DatabaseConnectionManager.getInstance());
    }

    @Autowired
    public HospitalDao(DatabaseConnectionManager dbManager) {
        this.dbManager = dbManager;
    }

    public void insert(Hospital hospital) {
        String sql = "INSERT INTO hospitals (id, name, region, latitude, longitude, has_heliport) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = dbManager.getConnection();
            PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, hospital.getId());
            pstmt.setString(2, hospital.getName());
            pstmt.setString(3, hospital.getRegion());
            pstmt.setDouble(4, hospital.getLatitude());
            pstmt.setDouble(5, hospital.getLongitude());
            pstmt.setInt(6, hospital.isHasHeliport() ? 1 : 0);
            
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error inserting hospital: " + e.getMessage());
        }
    }

    public void update(Hospital hospital) {
        String sql = "UPDATE hospitals SET name = ?, region = ?, latitude = ?, longitude = ?, has_heliport = ? WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
            PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, hospital.getName());
            pstmt.setString(2, hospital.getRegion());
            pstmt.setDouble(3, hospital.getLatitude());
            pstmt.setDouble(4, hospital.getLongitude());
            pstmt.setInt(5, hospital.isHasHeliport() ? 1 : 0);
            pstmt.setString(6, hospital.getId());
            
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error updating hospital: " + e.getMessage());
        }
    }

    public void delete(String id) {
        String sql = "DELETE FROM hospitals WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
            PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, id);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error deleting hospital: " + e.getMessage());
        }
    }

    public List<Hospital> findAll() {
        List<Hospital> hospitals = new ArrayList<>();
        String sql = "SELECT * FROM hospitals";
        
        try (Connection conn = dbManager.getConnection();
            PreparedStatement pstmt = conn.prepareStatement(sql);
            ResultSet rs = pstmt.executeQuery()) {
            
            while (rs.next()) {
                Hospital hospital = new Hospital(
                    rs.getString("id"),
                    rs.getString("name"),
                    rs.getString("region"),
                    rs.getDouble("latitude"),
                    rs.getDouble("longitude"),
                    rs.getInt("has_heliport") == 1
                );
                hospitals.add(hospital);
            }
        } catch (SQLException e) {
            System.err.println("Error fetching hospitals: " + e.getMessage());
        }
        return hospitals;
    }
}
