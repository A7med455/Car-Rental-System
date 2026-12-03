package com.carrental.system.service;

import com.carrental.system.model.Vehicle;
import com.carrental.system.repository.VehicleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class VehicleService {

    @Autowired
    private VehicleRepository vehicleRepository;

    // 1. Customer & Employee can view all vehicles
    public List<Vehicle> getAllVehicles() {
        return vehicleRepository.findAll();
    }

    // 2. Employee can add a new vehicle (FR 11)
    public Vehicle addVehicle(Vehicle vehicle) {
        vehicle.setStatus("AVAILABLE"); // Default status
        return vehicleRepository.save(vehicle);
    }

    // 3. Employee can update a vehicle (FR 22)
    public Vehicle updateVehicle(Long id, Vehicle updatedVehicle) {
        Vehicle existingVehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Vehicle not found"));

        existingVehicle.setBrand(updatedVehicle.getBrand());
        existingVehicle.setModel(updatedVehicle.getModel());
        existingVehicle.setYear(updatedVehicle.getYear());
        existingVehicle.setType(updatedVehicle.getType());
        existingVehicle.setColor(updatedVehicle.getColor());
        existingVehicle.setSeats(updatedVehicle.getSeats());
        existingVehicle.setDailyRate(updatedVehicle.getDailyRate());
        existingVehicle.setPlateNumber(updatedVehicle.getPlateNumber());
        if (updatedVehicle.getStatus() != null) {
            existingVehicle.setStatus(updatedVehicle.getStatus());
        }

        return vehicleRepository.save(existingVehicle);
    }

    // 4. Employee can remove a vehicle (FR 13)
    public String removeVehicle(Long id) {
        try {
            vehicleRepository.deleteById(id);
            return "Success: Vehicle removed.";
        } catch (Exception e) {
            return "Error: Cannot delete vehicle. It may have active or past reservations.";
        }
    }

    // 5. add  Vehicle Image
    public void addImageToVehicle(Long id, String imageUrl) {
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Vehicle not found"));

        if (vehicle.getImageUrls() == null) {
            vehicle.setImageUrls(new java.util.ArrayList<>());
        }
        vehicle.getImageUrls().add(imageUrl);
        vehicleRepository.save(vehicle);
    }

    // 6. Remove one image from a vehicle (returns true if it was found)
    public boolean removeImageFromVehicle(Long id, String imageUrl) {
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Vehicle not found"));

        if (vehicle.getImageUrls() == null || !vehicle.getImageUrls().remove(imageUrl)) {
            return false;
        }
        vehicleRepository.save(vehicle);
        return true;
    }
}
