package com.petstore.pet;

import com.petstore.pet.model.Pet;
import com.petstore.pet.model.PetStatus;
import io.javalin.http.BadRequestResponse;
import io.javalin.http.NotFoundResponse;

import java.io.InputStream;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class PetService {

    private final PetRepository repo;

    public PetService(PetRepository repo) {
        this.repo = repo;
    }

    public Pet addPet(Pet pet) {
        if (pet.getId() == null) {
            pet.setId(ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE));
        }
        repo.insert(pet);
        return pet;
    }

    public Pet updatePet(Pet pet) {
        if (!repo.updateById(pet)) {
            throw new NotFoundResponse("Pet not found");
        }
        return pet;
    }

    public List<Pet> findByStatus(String status) {
        try {
            PetStatus.fromValue(status);
        } catch (IllegalArgumentException e) {
            throw new BadRequestResponse("Invalid status value: " + status);
        }
        return repo.findByStatus(status);
    }

    public List<Pet> findByTags(List<String> tags) {
        return repo.findByTags(tags);
    }

    public Pet getPetById(long petId) {
        Pet pet = repo.findById(petId);
        if (pet == null) throw new NotFoundResponse("Pet not found");
        return pet;
    }

    public void updatePetByForm(long petId, String name, String status) {
        if (!repo.updateNameAndStatus(petId, name, status)) {
            throw new NotFoundResponse("Pet not found");
        }
    }

    public void deletePet(long petId) {
        if (!repo.deleteById(petId)) {
            throw new NotFoundResponse("Pet not found");
        }
    }

    public String uploadImage(long petId, InputStream imageStream, String filename) {
        try {
            byte[] bytes = imageStream.readAllBytes();
            String base64 = Base64.getEncoder().encodeToString(bytes);
            if (!repo.updatePhotoBase64(petId, base64)) {
                throw new NotFoundResponse("Pet not found");
            }
            return filename != null ? filename : "file";
        } catch (NotFoundResponse e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
