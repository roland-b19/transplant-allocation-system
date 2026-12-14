package com.transplant.repository;

import com.transplant.model.Donor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
public class DonorDao {
    private final DatabaseConnectionManager dbManager;

    public DonorDao() {
        this(DatabaseConnectionManager.getInstance());
    }

    @Autowired
    public DonorDao(DatabaseConnectionManager dbManager) {
        this.dbManager = dbManager;
    }

    public void insert(Donor donor) {
        String sql = "INSERT INTO donors (id, name, blood_type, region, cause_of_death) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = dbManager.getConnection();
            PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, donor.getId());
            pstmt.setString(2, donor.getName());
            pstmt.setString(3, donor.getBloodType());
            pstmt.setString(4, donor.getRegion());
            pstmt.setString(5, donor.getCauseOfDeath());
            
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error inserting donor: " + e.getMessage());
        }
    }

    public void update(Donor donor) {
        String sql = "UPDATE donors SET name = ?, blood_type = ?, region = ?, cause_of_death = ? WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
            PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, donor.getName());
            pstmt.setString(2, donor.getBloodType());
            pstmt.setString(3, donor.getRegion());
            pstmt.setString(4, donor.getCauseOfDeath());
            pstmt.setString(5, donor.getId());
            
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error updating donor: " + e.getMessage());
        }
    }

    public void delete(String id) {
        String sql = "DELETE FROM donors WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
            PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, id);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error deleting donor: " + e.getMessage());
        }
    }

    public List<Donor> findAll() {
        List<Donor> donors = new ArrayList<>();
        String sql = "SELECT * FROM donors";
        
        try (Connection conn = dbManager.getConnection();
            PreparedStatement pstmt = conn.prepareStatement(sql);
            ResultSet rs = pstmt.executeQuery()) {
            
            while (rs.next()) {
                Donor donor = new Donor(
                    rs.getString("id"),
                    rs.getString("name"),
                    rs.getString("blood_type"),
                    rs.getString("region"),
                    rs.getString("cause_of_death")
                );
                donors.add(donor);
            }
        } catch (SQLException e) {
            System.err.println("Error fetching donors: " + e.getMessage());
        }
        return donors;
    }
}
