package ua.tqs.tocanet.sportequipmentrenting.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.BookingFeedbackResponse;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.EquipmentAvailabilityResponse;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.PagedEquipmentResponse;
import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.BookingStatus;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.District;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentAvailability;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentCategory;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEBookingRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPERepositoryJpa;
import ua.tqs.tocanet.sportequipmentrenting.service.EquipmentService;
import ua.tqs.tocanet.sportequipmentrenting.service.NotificationService;

import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;


@RestController
@RequestMapping("/items")
public class EquipmentController {

	private final SPERepositoryJpa jpaRepo;
	private final EquipmentService service;
	private final SPEBookingRepository bookingRepository;
	private final NotificationService notificationService;

	public EquipmentController(SPERepositoryJpa jpaRepo,
                               EquipmentService service,
                               SPEBookingRepository bookingRepository,
                               NotificationService notificationService) {
        this.jpaRepo = jpaRepo;
        this.service = service;
        this.bookingRepository = bookingRepository;
        this.notificationService = notificationService;
    }

	@GetMapping
	public PagedEquipmentResponse searchItems(
		@RequestParam(required = false) String search,
		@RequestParam(required = false) EquipmentCategory category,
		@RequestParam(required = false) District district,
		@RequestParam(required = false) BigDecimal maxPrice,

		@RequestParam(required = false, defaultValue = "AND") String match,

		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "5") int size
	) {

	boolean hasFilters =
			category != null ||
			district != null ||
			maxPrice != null;

	// ----- SEM FILTROS (apenas search) -----
	if (!hasFilters) {
			PageRequest pageable = PageRequest.of(page, size);
			Page<Equipment> result =
					(search == null || search.isBlank())
							? jpaRepo.findAll(pageable)
							: jpaRepo.findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
									search, search, pageable);

			return new PagedEquipmentResponse(
					result.getContent(),
					result.getNumber(),
					result.getSize(),
					result.getTotalElements(),
					result.getTotalPages()
			);
	}

	// ----- COM FILTROS (usa a lógica AND/OR do service) -----
	List<Equipment> all =
			service.filterEquipment(search, category, district, maxPrice, match);

	int start = Math.min(page * size, all.size());
	int end = Math.min(start + size, all.size());
	int totalPages = (int) Math.ceil((double) all.size() / size);

	return new PagedEquipmentResponse(
			all.subList(start, end),
			page, size, all.size(), totalPages
	);
	}


	//GET equipment by id
	@GetMapping("/{id}")
	public ResponseEntity<Equipment> getEquipmentById(@PathVariable Long id) {
		Equipment equipment = jpaRepo.findById(id)
				.orElseThrow(() -> new IllegalArgumentException("Equipment not found: " + id));

		return ResponseEntity.ok(equipment);
	}


	//GET availability by id
	@GetMapping("/{id}/availability")
	public ResponseEntity<EquipmentAvailabilityResponse> getEquipmentAvailability(@PathVariable Long id) {
		Equipment equipment = jpaRepo.findById(id)
				.orElseThrow(() -> new IllegalArgumentException("Equipment not found: " + id));

		EquipmentAvailabilityResponse resp = new EquipmentAvailabilityResponse(
				equipment.getId(),
				equipment.getAvailabilityStatus()
		);
		return ResponseEntity.ok(resp);
	}

	//GET items by owner id
	@GetMapping("/owner/{ownerId}")
	public List<Equipment> getItemsByOwner(@PathVariable Long ownerId) {
			return jpaRepo.findByOwnerId(ownerId);
	}

	//POST item
	@PostMapping
	public ResponseEntity<Equipment> createItem(@Valid @RequestBody Equipment equipment,
											UriComponentsBuilder uriBuilder) {
		equipment.setId(null);

		Equipment saved = jpaRepo.save(equipment);

		URI location = uriBuilder
				.path("/items/{id}")
				.buildAndExpand(saved.getId())
				.toUri();

		return ResponseEntity.created(location).body(saved);
	}


	//PUT atualizacao do item
	@PutMapping("/{id}")
	public ResponseEntity<Equipment> updateItem(@PathVariable Long id,
                                            @RequestBody Equipment updates) {
		Equipment existing = jpaRepo.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipment not found"));

		// name
		if (updates.getName() != null && !updates.getName().isBlank()) {
			existing.setName(updates.getName());
		}

		// description
		if (updates.getDescription() != null && !updates.getDescription().isBlank()) {
			existing.setDescription(updates.getDescription());
		}

		// category (enum)
		if (updates.getCategory() != null) {
			existing.setCategory(updates.getCategory());
		}

		// hourlyRate
		if (updates.getHourRate() != null) {
			existing.setHourRate(updates.getHourRate());
		}

		// availabilityStatus (enum)
		if (updates.getAvailabilityStatus() != null) {
			existing.setAvailabilityStatus(updates.getAvailabilityStatus());
		}

		// condition (enum)
		if (updates.getCondition() != null) {
			existing.setCondition(updates.getCondition());
		}

		// brand
		if (updates.getBrand() != null) {
			existing.setBrand(updates.getBrand());
		}

		// model
		if (updates.getModel() != null) {
			existing.setModel(updates.getModel());
		}

		// size
		if (updates.getSize() != null) {
			existing.setSize(updates.getSize());
		}

		// district (enum)
		if (updates.getDistrict() != null) {
			existing.setDistrict(updates.getDistrict());
		}

		Equipment saved = jpaRepo.save(existing);

		// buscar bookings ativos desse equipamento
		List<Booking> activeBookings =
				bookingRepository.findByEquipment_IdAndStatusInAndEndDateGreaterThanEqual(
						saved.getId(),
						List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED),
						java.time.LocalDate.now()
				);

		//notificar users com reserva ativa
		notificationService.notifyUsersEquipmentEdited(saved, activeBookings);


		return ResponseEntity.ok(saved);
	}

	//PATCH ativacao/desativacao do item
	@PatchMapping("/{id}/activate")
    public ResponseEntity<Equipment> setActive(@PathVariable Long id, @RequestParam("active") boolean active) {
        Equipment existing = jpaRepo.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipment not found"));

        if (active) {
            existing.setAvailabilityStatus(EquipmentAvailability.AVAILABLE);
        } else {
            existing.setAvailabilityStatus(EquipmentAvailability.UNAVAILABLE);
        }

        Equipment saved = jpaRepo.save(existing);
        return ResponseEntity.ok(saved);
    }


	//DELETE item
	@DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> deleteItem(@PathVariable Long id) {

        Equipment equipment = jpaRepo.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Equipment not found with id: " + id
                        ));

        // verifica se há reservas ativas (PENDING ou CONFIRMED) a partir de hoje
        boolean hasActiveBookings = bookingRepository
                .existsByEquipment_IdAndStatusInAndEndDateGreaterThanEqual(
                        equipment.getId(),
                        List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED),
                        LocalDate.now()
                );

        if (hasActiveBookings) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Não é possível apagar: existem reservas ativas para este equipamento."
            );
        }

        // @OneToMany(cascade = ALL, orphanRemoval = true) em Equipment.images
        jpaRepo.delete(equipment);
        return ResponseEntity.noContent().build(); 
    }

	@GetMapping("/{id}/feedback")
	public ResponseEntity<java.util.List<BookingFeedbackResponse>> getFeedbackForEquipment(@PathVariable Long id) {

		// garantir que o equipamento existe
		Equipment equipment = jpaRepo.findById(id)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"Equipment not found with id: " + id
				));

		var bookingsWithFeedback =
				bookingRepository.findByEquipment_IdAndRatingIsNotNullOrderByEndDateDesc(equipment.getId());

		var dtoList = bookingsWithFeedback.stream()
				.map(b -> new BookingFeedbackResponse(
						b.getId(),
						b.getRating(),
						b.getFeedbackComment(),
						b.getFeedbackCreatedAt() != null
                            ? b.getFeedbackCreatedAt()
                            : (b.getEndDate() != null ? b.getEndDate().atStartOfDay() : null),
						b.getRenter() != null ? b.getRenter().getName() : "Utilizador"
				))
				.toList();

		return ResponseEntity.ok(dtoList);
	}


	
}
