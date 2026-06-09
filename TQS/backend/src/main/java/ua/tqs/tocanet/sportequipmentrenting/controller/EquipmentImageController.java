package ua.tqs.tocanet.sportequipmentrenting.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.EquipmentImage;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEImgRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPERepositoryJpa;

import java.io.IOException;
import java.nio.file.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;


@RestController
@RequestMapping("/items")
public class EquipmentImageController {

    @Value("${file.upload-dir}")
    private String uploadDir;

    private final SPERepositoryJpa equipmentRepo;
    private final SPEImgRepository imageRepo;

    public EquipmentImageController(SPERepositoryJpa equipmentRepo, SPEImgRepository imageRepo) {
        this.equipmentRepo = equipmentRepo;
        this.imageRepo = imageRepo;
    }

    //POST imagem
    @PostMapping("/{id}/images")
    public ResponseEntity<Map<String, Object>> uploadImage(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "cover", required = false, defaultValue = "false") boolean cover
    ) throws IOException {

        Equipment equipment = equipmentRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Equipment not found: " + id));

        if (file.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        //path absoluto: <working dir>/equipment_images
        Path root = Paths.get(uploadDir).toAbsolutePath().normalize();

        //folder: <root>/<id>/
        Path equipmentFolder = root.resolve(String.valueOf(id));
        Files.createDirectories(equipmentFolder);

        String originalFilename = file.getOriginalFilename();
        String safeFilename = (originalFilename == null || originalFilename.isBlank())
                ? "image"
                : originalFilename.replaceAll("[^a-zA-Z0-9._-]", "_");

        String fileName = System.currentTimeMillis() + "_" + safeFilename;

        Path targetPath = equipmentFolder.resolve(fileName).normalize();

        Files.createDirectories(targetPath.getParent());

        file.transferTo(targetPath.toFile());

        String relativeUrl = "/equipment_images/" + id + "/" + fileName;

        EquipmentImage img = new EquipmentImage();
        img.setImageUrl(relativeUrl);

        if (cover) {
            //se esta imagem é capa, remove cover das anteriores
            if (equipment.getImages() != null) {
                equipment.getImages().forEach(i -> i.setCover(false));
            }
            img.setCover(true);
        } 
        else {
            img.setCover(false);
        }

        img.setEquipment(equipment);

        imageRepo.save(img);
        equipment.getImages().add(img);

        Map<String, Object> body = new HashMap<>();
        body.put("id", img.getId());
        body.put("imageUrl", img.getImageUrl());
        body.put("cover", img.isCover());

        return ResponseEntity.ok(body);
    }


    @DeleteMapping("/{id}/images/{imageId}")
    public ResponseEntity<Void> deleteImage(
        @PathVariable Long itemId,
        @PathVariable Long imageId) {
    
        //ver se a imagem existe
        EquipmentImage img = imageRepo.findById(imageId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Image not found: " + imageId
                ));

        Equipment equipment = img.getEquipment();
        if (equipment == null || !equipment.getId().equals(itemId)) {
            //a imagem não pertence a este item
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Image does not belong to equipment " + itemId
            );
        }

        //remover do disco
        try {
            String imageUrl = img.getImageUrl(); 
            if (imageUrl != null && imageUrl.startsWith("/equipment_images/")) {
                String relativePath = imageUrl.substring("/equipment_images/".length()); 

                Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
                Path filePath = root.resolve(relativePath).normalize();

                Files.deleteIfExists(filePath);
            }
        } 
        catch (IOException ex) {
            System.err.println("Falha a apagar ficheiro físico da imagem " + imageId + ": " + ex.getMessage());
        }

        //remover da lista de imagens do equipamento
        equipment.getImages().remove(img);

        imageRepo.delete(img);

        return ResponseEntity.noContent().build();
    }


    @PutMapping("/{id}/images/order")
    public ResponseEntity<Void> reorderImages(@PathVariable Long id, @RequestBody List<Long> orderedIds) {
        Equipment eq = equipmentRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipment not found"));

        Map<Long, EquipmentImage> map = eq.getImages().stream()
                .collect(Collectors.toMap(EquipmentImage::getId, img -> img));

        for (int i = 0; i < orderedIds.size(); i++) {
            Long imgId = orderedIds.get(i);
            EquipmentImage img = map.get(imgId);
            if (img != null) {
                img.setSortIndex(i);
                img.setCover(i == 0); //primeira imagem é capa
            }
        }

        equipmentRepo.save(eq);
        return ResponseEntity.noContent().build();
    }

}
