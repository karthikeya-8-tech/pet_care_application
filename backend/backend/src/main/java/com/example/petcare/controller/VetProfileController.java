package com.example.petcare.controller;

import com.example.petcare.entity.User;
import com.example.petcare.entity.VetProfile;
import com.example.petcare.repository.UserRepository;
import com.example.petcare.repository.VetProfileRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;

@RestController
@RequestMapping("/api/vet")
public class VetProfileController {

    private final UserRepository userRepo;
    private final VetProfileRepository vetRepo;

    public VetProfileController(UserRepository userRepo, VetProfileRepository vetRepo) {
        this.userRepo = userRepo;
        this.vetRepo = vetRepo;
    }

    /* ================= HELPERS ================= */

    private VetProfile getOrCreateProfile(String email) {
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        return vetRepo.findByUserId(user.getId())
                .orElseGet(() -> {
                    VetProfile v = new VetProfile();
                    v.setUserId(user.getId());
                    v.setApproved(false);
                    return vetRepo.save(v);
                });
    }

    /* ================= GET PROFILE ================= */

    @GetMapping("/profile")
    public ResponseEntity<VetProfile> getProfile(
            @AuthenticationPrincipal String email
    ) {
        return ResponseEntity.ok(getOrCreateProfile(email));
    }

    /* ================= UPDATE PROFILE ================= */

    @PutMapping("/profile")
    public ResponseEntity<VetProfile> updateProfile(
            @AuthenticationPrincipal String email,
            @RequestBody VetProfile updated
    ) {
        VetProfile profile = getOrCreateProfile(email);

        profile.setName(updated.getName());
        profile.setClinicName(updated.getClinicName());
        profile.setSpecialization(updated.getSpecialization());
        profile.setPhone(updated.getPhone());
        profile.setClinicAddress(updated.getClinicAddress());

        vetRepo.save(profile);
        return ResponseEntity.ok(profile);
    }

    /* ================= PHOTO UPLOAD ================= */

    @PostMapping(
        value = "/profile/photo",
        consumes = "multipart/form-data"
    )
    public ResponseEntity<?> uploadPhoto(
            @AuthenticationPrincipal String email,
            @RequestParam("file") MultipartFile file
    ) throws Exception {

        if (file.isEmpty()) {
            throw new RuntimeException("File is empty");
        }

        VetProfile profile = getOrCreateProfile(email);

        String fileName = "vet_" + profile.getUserId() + ".jpg";
        String baseDir = System.getProperty("user.dir")
                + File.separator + "uploads"
                + File.separator + "vet"
                + File.separator + "profile";

        File dir = new File(baseDir);
        if (!dir.exists()) dir.mkdirs();

        File dest = new File(dir, fileName);
        file.transferTo(dest);

        profile.setPhotoPath("vet/profile/" + fileName);
        vetRepo.save(profile);

        return ResponseEntity.ok("Vet photo uploaded");
    }

    /* ================= CERTIFICATE UPLOAD ================= */

    @PostMapping(
        value = "/profile/certificate",
        consumes = "multipart/form-data"
    )
    public ResponseEntity<?> uploadCertificate(
            @AuthenticationPrincipal String email,
            @RequestParam("file") MultipartFile file
    ) throws Exception {

        if (file.isEmpty()) {
            throw new RuntimeException("File is empty");
        }

        VetProfile profile = getOrCreateProfile(email);

        String ext = file.getOriginalFilename()
                .substring(file.getOriginalFilename().lastIndexOf("."));

        String fileName = "vet_" + profile.getUserId() + "_cert" + ext;

        String baseDir = System.getProperty("user.dir")
                + File.separator + "uploads"
                + File.separator + "vet"
                + File.separator + "certificates";

        File dir = new File(baseDir);
        if (!dir.exists()) dir.mkdirs();

        File dest = new File(dir, fileName);
        file.transferTo(dest);

        profile.setCertificatePath("vet/certificates/" + fileName);
        profile.setApproved(false);
        vetRepo.save(profile);

        return ResponseEntity.ok("Certificate uploaded, pending admin approval");
    }
}
