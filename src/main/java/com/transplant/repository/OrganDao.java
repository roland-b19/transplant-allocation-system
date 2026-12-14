package com.transplant.repository;

import com.transplant.model.Organ;
import com.transplant.model.Heart;
import com.transplant.model.Kidney;
import com.transplant.model.Liver;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Repository
public class OrganDao {
    private final DatabaseConnectionManager dbManager;
    private final DateTimeFormatter formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    public OrganDao() {
        this(DatabaseConnectionManager.getInstance());
    }

    @Autowired
    public OrganDao(DatabaseConnectionManager dbManager) {
        this.dbManager = dbManager;
    }

    public void insert(Organ organ) {
        String sql = "INSERT INTO organs (id, donor_id, organ_type, origin_hospital_id, extraction_timestamp) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = dbManager.getConnection();
            PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, organ.getId());
            pstmt.setString(2, organ.getDonorId());
            pstmt.setString(3, organ.getClass().getSimpleName()); // Heart, Kidney, or Liver
            pstmt.setString(4, organ.getOriginHospitalId());
            pstmt.setString(5, organ.getExtractionTimestamp().format(formatter));
            
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error inserting organ: " + e.getMessage());
        }
    }

    public void update(Organ organ) {
        String sql = "UPDATE organs SET donor_id = ?, organ_type = ?, origin_hospital_id = ?, extraction_timestamp = ? WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
            PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, organ.getDonorId());
            pstmt.setString(2, organ.getClass().getSimpleName());
            pstmt.setString(3, organ.getOriginHospitalId());
            pstmt.setString(4, organ.getExtractionTimestamp().format(formatter));
            pstmt.setString(5, organ.getId());
            
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error updating organ: " + e.getMessage());
        }
    }

    public void delete(String organId) {
        String sql = "DELETE FROM organs WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
            PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, organId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error deleting organ: " + e.getMessage());
        }
    }

    public List<Organ> findAll() {
        List<Organ> organs = new ArrayList<>();
        String sql = "SELECT * FROM organs";
        
        try (Connection conn = dbManager.getConnection();
            PreparedStatement pstmt = conn.prepareStatement(sql);
            ResultSet rs = pstmt.executeQuery()) {
            
            while (rs.next()) {
                String id = rs.getString("id");
                String donorId = rs.getString("donor_id");
                String type = rs.getString("organ_type");
                String hospitalId = rs.getString("origin_hospital_id");
                LocalDateTime extractionTime = LocalDateTime.parse(rs.getString("extraction_timestamp"), formatter);

                Organ organ = switch (type) {
                    case "Heart" -> new Heart(id, donorId, hospitalId, extractionTime);
                    case "Kidney" -> new Kidney(id, donorId, hospitalId, extractionTime);
                    case "Liver" -> new Liver(id, donorId, hospitalId, extractionTime);
                    default -> throw new IllegalStateException("Unexpected organ type: " + type);
                };
                organs.add(organ);
            }
        } catch (SQLException | IllegalStateException e) {
            System.err.println("Error fetching organs: " + e.getMessage());
        }
        return organs;
    }
}
