package ua.tqs.tocanet.sportequipmentrenting.dataLoaders;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.DependsOn;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import ua.tqs.tocanet.sportequipmentrenting.model.User;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEUserRepository;

import java.util.ArrayList;
import java.util.List;

@Component
@Order(1)
@DependsOn("entityManagerFactory") // ensures tables exist before seeding (ddl-auto=update/create)
public class UserDataLoader implements CommandLineRunner {

  private final SPEUserRepository userRepo;
  private final PasswordEncoder encoder;

  public UserDataLoader(SPEUserRepository userRepo, PasswordEncoder encoder) {
    this.userRepo = userRepo;
    this.encoder = encoder;
  }

  @Override
  public void run(String... args) {
    List<UserSeed> seeds = new ArrayList<>();

    // 1 admin
    seeds.add(new UserSeed("Admin", "admin@tocanet.pt", "pass", false, false, true));

    // 10 owners
    for (int i = 1; i <= 10; i++) {
      seeds.add(new UserSeed(
          "Owner " + i,
          "owner" + i + "@tocanet.pt",
          "pass",
          true,  // isOwner
          false, // isRenter
          false  // isAdmin
      ));
    }

    // 5 renters
    for (int i = 1; i <= 5; i++) {
      seeds.add(new UserSeed(
          "Renter " + i,
          "renter" + i + "@tocanet.pt",
          "pass",
          false,
          true,
          false
      ));
    }

    int created = 0;
    for (UserSeed s : seeds) {
      if (userRepo.findByEmail(s.email()).isPresent()) continue;

      User u = new User();
      u.setName(s.name());
      u.setEmail(s.email());
      u.setPassword(encoder.encode(s.rawPassword()));
      u.setOwner(s.isOwner());
      u.setRenter(s.isRenter());
      u.setAdmin(s.isAdmin());

      userRepo.save(u);
      created++;
    }

    System.out.println("[UserDataLoader] Seeded users created: " + created);
  }

  private record UserSeed(
      String name,
      String email,
      String rawPassword,
      boolean isOwner,
      boolean isRenter,
      boolean isAdmin
  ) {}
}
