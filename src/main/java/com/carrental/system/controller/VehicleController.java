package com.carrental.system.controller;

import com.carrental.system.model.Vehicle;
import com.carrental.system.service.FileStorageService;
import com.carrental.system.service.VehicleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/vehicles")
@CrossOrigin(origins = "http://localhost:5173")
public class VehicleController {

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private VehicleService vehicleService; // Only use the service!

    // GET: View all vehicles
    @GetMapping
    public List<Vehicle> getAllVehicles() {
        return vehicleService.getAllVehicles();
    }

    // POST: Add a new vehicle
    @PostMapping
    public ResponseEntity<Vehicle> addVehicle(@RequestBody Vehicle vehicle) {
        return ResponseEntity.ok(vehicleService.addVehicle(vehicle));
    }

    // PUT: Update a vehicle
    @PutMapping("/{id}")
    public ResponseEntity<Vehicle> updateVehicle(@PathVariable Long id, @RequestBody Vehicle vehicle) {
        return ResponseEntity.ok(vehicleService.updateVehicle(id, vehicle));
    }

    // DELETE: Remove a vehicle
    @DeleteMapping("/{id}")
    public ResponseEntity<String> removeVehicle(@PathVariable Long id) {
        String response = vehicleService.removeVehicle(id);
        if (response.startsWith("Error")) {
            return ResponseEntity.badRequest().body(response);
        }
        return ResponseEntity.ok(response);
    }

    // POST: Upload Image
    @PostMapping("/{id}/upload-image")
    public ResponseEntity<String> uploadVehicleImage(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {
        try {
            String fileUrl = fileStorageService.saveFile(file);
            // Tell the service to add this URL to the list
            vehicleService.addImageToVehicle(id, fileUrl);
            return ResponseEntity.ok("Image uploaded successfully: " + fileUrl);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error uploading image: " + e.getMessage());
        }
    }
}