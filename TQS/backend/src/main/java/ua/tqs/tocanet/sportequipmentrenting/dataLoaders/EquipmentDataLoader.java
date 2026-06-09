package ua.tqs.tocanet.sportequipmentrenting.dataLoaders;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.EquipmentImage;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.District;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentAvailability;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentCategory;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentCondition;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPERepositoryJpa;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Component
@Order(2)
public class EquipmentDataLoader implements CommandLineRunner {

  private final SPERepositoryJpa repository;

  //change seed for a different dataset
  private final Random rnd = new Random(42);

  public EquipmentDataLoader(SPERepositoryJpa repository) {
    this.repository = repository;
  }

  @Override
  public void run(String... args) {
    if (repository.count() > 0) return;

    List<Equipment> items = new ArrayList<>();

    //at least 2 per category
    for (EquipmentCategory cat : EquipmentCategory.values()) {
      List<ItemTemplate> templates = templatesFor(cat);

     if (templates == null || templates.isEmpty()) continue;

        for (ItemTemplate t : templates) {
        Equipment e = new Equipment(
            t.name,
            t.description,
            cat,
            randomRate(t.minRate, t.maxRate),
            pickAvailabilityMostlyAvailable(),
            pickCondition(),
            t.brand,
            t.model,
            t.size,
            randomOwnerId1to10(),
            randomDistrict()
        );

        addImages(e, t.imageKeywords);
        items.add(e);
        }
    }

    repository.saveAll(items);
  }

  /* =========================
     REALISTIC TEMPLATES (2 per category)
     ========================= */
  private List<ItemTemplate> templatesFor(EquipmentCategory c) {
    return switch (c) {
      case FOOTBALL -> List.of(
          new ItemTemplate(
              "Bola de Futebol T5 (treino)",
              "Bola tamanho 5, toque macio e costuras reforçadas, ideal para relvado e sintético.",
              "Adidas", "Tango Training", "T5",
              2.00, 4.00,
              List.of("football ball", "soccer ball")
          ),
          new ItemTemplate(
              "Chuteiras FG 42",
              "Chuteiras para relva natural, pitões firm-ground, boa tração e conforto.",
              "Nike", "Tiempo Club", "42",
              2.00, 3.50,
              List.of("soccer cleats", "football boots")
          ),
          new ItemTemplate(
            "Bola de Futebol Sala (Futsal) T4",
            "Bola de futsal tamanho 4, ressalto reduzido, ideal para piso indoor.",
            "Adidas", "Futsal Sala", "T4",
            2.00, 4.00,
            List.of("futsal ball", "indoor soccer ball")
        ),
        new ItemTemplate(
            "Luvas Guarda-Redes 10",
            "Luvas com palma aderente, boa amortização e punho ajustável.",
            "Uhlsport", "Starter Soft", "10",
            2.00, 4.50,
            List.of("goalkeeper gloves", "soccer goalkeeper gloves")
        )
      );

      case BASKETBALL -> List.of(
          new ItemTemplate(
              "Bola Basquetebol T7",
              "Bola tamanho 7 com boa aderência, indicada para indoor/outdoor.",
              "Spalding", "TF-500", "T7",
              2.00, 4.00,
              List.of("basketball", "basketball ball")
          ),
          new ItemTemplate(
              "Rede + Aro Portátil",
              "Aro portátil para treinos, estrutura reforçada e rede resistente.",
              "Generic", "Portable Hoop", "Standard",
              3.00, 6.50,
              List.of("basketball hoop", "basketball rim")
          )
      );

      case TENNIS -> List.of(
          new ItemTemplate(
              "Raquete Ténis Intermédia 285g",
              "Raquete equilibrada (285g), boa combinação de controlo e potência, cordas recentes.",
              "Wilson", "Blade 285", "Grip 3",
              3.50, 6.50,
              List.of("tennis racket", "tennis racquet")
          ),
          new ItemTemplate(
              "Tubo Bolas Ténis (4x)",
              "Bolas pressurizadas para piso duro; tubo selado com 4 bolas.",
              "Dunlop", "Fort All Court", "Tubo 4",
              1.00, 2.50,
              List.of("tennis balls", "tennis ball can")
          )
      );

      case BASEBALL -> List.of(
          new ItemTemplate(
              "Luvas Baseball (13\")",
              "Luva 13 polegadas para campo, couro resistente e bom encaixe.",
              "Rawlings", "Player Preferred", "13\"",
              2.50, 5.00,
              List.of("baseball glove", "baseball mitt")
          ),
          new ItemTemplate(
              "Taco Baseball 34\"",
              "Taco 34 polegadas, bom balanço para treino/recreativo.",
              "Louisville", "Slugger", "34\"",
              2.50, 5.50,
              List.of("baseball bat", "baseball bat wood")
          )
      );

      case VOLLEYBALL -> List.of(
          new ItemTemplate(
              "Bola Voleibol (oficial)",
              "Bola com toque macio e boa estabilidade em jogo.",
              "Mikasa", "V200W Style", "Standard",
              2.00, 4.00,
              List.of("volleyball", "volleyball ball")
          ),
          new ItemTemplate(
              "Rede Voleibol Portátil",
              "Rede ajustável para jogos em praia/parque, montagem rápida.",
              "Generic", "Portable Net", "9m",
              3.00, 6.00,
              List.of("volleyball net", "beach volleyball net")
          )
      );

      case GOLF -> List.of(
          new ItemTemplate(
              "Saco de Golfe (carry)",
              "Saco leve com alças, bolsos múltiplos e bom equilíbrio no transporte.",
              "Titleist", "Players 4", "Carry",
              3.00, 6.50,
              List.of("golf bag", "golf carry bag")
          ),
          new ItemTemplate(
              "Conjunto de Tacos (starter)",
              "Conjunto básico para iniciantes, inclui ferro, wedge e putter.",
              "Callaway", "Starter Set", "Standard",
              6.00, 12.00,
              List.of("golf clubs", "golf club set")
          )
      );

      case PADDLE -> List.of(
          new ItemTemplate(
              "Raquete Padel (controlo)",
              "Raquete com foco em controlo, superfície rugosa para efeito.",
              "Bullpadel", "Control Pro", "One Size",
              3.50, 7.50,
              List.of("padel racket", "padel racquet")
          )
      );

      case SWIMMING -> List.of(
          new ItemTemplate(
              "Óculos Natação Anti-Embaciamento",
              "Óculos com vedação confortável e tratamento anti-fog.",
              "Speedo", "Hydropulse", "One Size",
              1.00, 2.50,
              List.of("swimming goggles", "goggles swimming")
          )
      );

      case SURFING -> List.of(
          new ItemTemplate(
              "Prancha Surf 6'6\" (funboard)",
              "Funboard versátil, boa estabilidade para iniciantes/intermédios.",
              "Generic", "Funboard 6'6", "6'6\"",
              6.00, 12.00,
              List.of("surfboard", "surf board ocean")
          ),
          new ItemTemplate(
              "Fato Neoprene 4/3 M",
              "Fato 4/3mm, indicado para água fresca, boa elasticidade.",
              "O'Neill", "Epic 4/3", "M",
              4.00, 8.50,
              List.of("wetsuit", "surf wetsuit")
          )
      );

      case CAMPING -> List.of(

          new ItemTemplate(
              "Saco Cama 10°C",
              "Saco-cama confortável para meia estação, fácil de transportar.",
              "Quechua", "Forclaz 10", "M",
              2.00, 4.50,
              List.of("sleeping bag", "camp sleeping bag")
          )
      );

      case HIKING -> List.of(
          new ItemTemplate(
              "Bastões Caminhada (par)",
              "Bastões telescópicos com punho ergonómico e ponteiras intercambiáveis.",
              "Black Diamond", "Trail", "Adjustable",
              2.00, 4.50,
              List.of("trekking poles", "hiking poles")
          ),
          new ItemTemplate(
              "Mochila Hiking 30L",
              "Mochila 30L com boa ventilação e suporte lombar.",
              "Osprey", "Hikelite 30", "30L",
              3.00, 6.50,
              List.of("hiking backpack", "backpack hiking")
          )
      );

      case CLIMBING -> List.of(
          new ItemTemplate(
              "Arnês Escalada M",
              "Arnês confortável, ajustável, indicado para escalada desportiva.",
              "Petzl", "Corax", "M",
              3.00, 6.00,
              List.of("climbing harness", "rock climbing harness")
          ),
          new ItemTemplate(
              "Capacete Escalada",
              "Capacete leve para proteção em escalada e via ferrata.",
              "Black Diamond", "Half Dome", "One Size",
              2.50, 5.00,
              List.of("climbing helmet", "rock climbing helmet")
          )
      );

      case GYM_EQUIPMENT -> List.of(
          new ItemTemplate(
              "Kettlebell 16kg",
              "Kettlebell 16kg para treino funcional e força.",
              "Generic", "Cast Iron 16", "16kg",
              2.00, 4.50,
              List.of("kettlebell", "kettlebell workout")
          ),
          new ItemTemplate(
              "Halteres Ajustáveis (par)",
              "Par de halteres ajustáveis, ideal para treino em casa.",
              "Bowflex", "SelectTech", "Adjustable",
              4.00, 9.00,
              List.of("adjustable dumbbells", "dumbbells gym")
          )
      );

      case YOGA -> List.of(
          new ItemTemplate(
              "Tapete Yoga Antiderrapante",
              "Tapete com boa aderência e espessura confortável para prática diária.",
              "Manduka", "Begin", "Standard",
              1.00, 2.50,
              List.of("yoga mat", "yoga mat studio")
          ),
          new ItemTemplate(
              "Blocos Yoga (par)",
              "Blocos em espuma densa para apoio e alinhamento postural.",
              "Generic", "Yoga Blocks", "2x",
              0.80, 2.00,
              List.of("yoga blocks", "yoga block")
          )
      );

      case PILATES -> List.of(
          new ItemTemplate(
              "Bola Pilates 65cm",
              "Bola 65cm anti-derrapante para treino de core e postura.",
              "Generic", "Gym Ball", "65cm",
              1.00, 2.50,
              List.of("pilates ball", "exercise ball")
          ),
          new ItemTemplate(
              "Faixa Elástica (resistência)",
              "Faixa elástica para exercícios de pilates e mobilidade.",
              "TheraBand", "Resistance Band", "Medium",
              0.80, 2.00,
              List.of("resistance band", "exercise band")
          )
      );

      case CROSSFIT -> List.of(
          new ItemTemplate(
              "Corda Saltar (speed rope)",
              "Corda rápida com rolamentos, ideal para double unders.",
              "Rogue", "SR-1", "One Size",
              1.20, 3.00,
              List.of("speed rope", "jump rope")
          ),
          new ItemTemplate(
              "Wall Ball 9kg",
              "Bola medicinal 9kg para lançamentos e exercícios funcionais.",
              "Generic", "Wall Ball", "9kg",
              2.00, 4.50,
              List.of("medicine ball", "wall ball")
          )
      );

      case CARDIO -> List.of(
          new ItemTemplate(
              "Cinta Cardio (HR monitor)",
              "Cinta de frequência cardíaca, compatível com apps fitness.",
              "Polar", "H10", "One Size",
              1.50, 3.50,
              List.of("heart rate monitor", "fitness heart rate strap")
          ),
          new ItemTemplate(
              "Step Aeróbica",
              "Step ajustável para treino cardio e tonificação.",
              "Reebok", "Step", "Standard",
              1.50, 3.50,
              List.of("aerobic step", "fitness step platform")
          )
      );

      case CYCLING -> List.of(
          new ItemTemplate(
              "Capacete Ciclismo M",
              "Capacete leve com boa ventilação e ajuste confortável.",
              "Giro", "Aeon", "M",
              1.50, 3.50,
              List.of("cycling helmet", "bike helmet")
          ),
          new ItemTemplate(
              "Bomba de Pé",
              "Bomba com manómetro, compatível presta/schrader.",
              "Topeak", "JoeBlow", "One Size",
              1.00, 2.50,
              List.of("bike pump", "floor pump bicycle")
          )
      );

      case ROAD_CYCLING -> List.of(
          new ItemTemplate(
              "Sapatos Estrada 43",
              "Sapatos de ciclismo de estrada, sola rígida e bom aperto.",
              "Shimano", "RC300", "43",
              2.00, 4.50,
              List.of("road cycling shoes", "cycling shoes road")
          ),
          new ItemTemplate(
              "Óculos Ciclismo (UV400)",
              "Óculos com proteção UV e boa cobertura lateral.",
              "Oakley", "Radar EV", "One Size",
              1.50, 3.50,
              List.of("cycling sunglasses", "bike sunglasses")
          )
      );

      case MOUNTAIN_BIKING -> List.of(
          new ItemTemplate(
              "Capacete BTT L (pala)",
              "Capacete BTT com pala e proteção adicional para trilhos.",
              "Fox", "Flux", "L",
              1.50, 3.80,
              List.of("mountain bike helmet", "mtb helmet")
          ),
          new ItemTemplate(
              "Mochila Hidratação 2L",
              "Mochila com bolsa de água 2L, ideal para trilhos longos.",
              "CamelBak", "Classic 2L", "2L",
              1.80, 4.00,
              List.of("hydration backpack", "camelbak")
          )
      );

      case BMX -> List.of(
          new ItemTemplate(
              "Capacete BMX",
              "Capacete tipo skate/BMX com espuma densa e boa cobertura.",
              "Pro-Tec", "Classic", "M",
              1.50, 3.50,
              List.of("bmx helmet", "skate helmet")
          ),
          new ItemTemplate(
              "Luvas BMX M",
              "Luvas para grip e proteção em manobras.",
              "Fox", "Dirtpaw", "M",
              1.00, 2.50,
              List.of("bmx gloves", "mountain bike gloves")
          )
      );

      case BOXING -> List.of(
          new ItemTemplate(
              "Luvas Boxe 14oz",
              "Luvas 14oz para treino, acolchoamento equilibrado.",
              "Everlast", "Powerlock", "14oz",
              2.00, 4.50,
              List.of("boxing gloves", "boxing glove")
          ),
          new ItemTemplate(
              "Saco Boxe (com correntes)",
              "Saco de boxe para treino de potência e resistência.",
              "Everlast", "Heavy Bag", "Standard",
              4.00, 9.00,
              List.of("punching bag", "boxing bag")
          )
      );

      case MARTIAL_ARTS -> List.of(
  
        
          new ItemTemplate(
              "Luvas MMA M",
              "Luvas MMA para treino, boa mobilidade e proteção.",
              "Venum", "Contender", "M",
              1.50, 3.80,
              List.of("mma gloves", "martial arts gloves")
          )
      );

      case WRESTLING -> List.of(
          new ItemTemplate(
              "Sapatilhas Wrestling 42",
              "Sapatilhas com boa tração e estabilidade lateral.",
              "Asics", "Matflex", "42",
              2.00, 4.50,
              List.of("wrestling shoes", "wrestling footwear")
          )
      
      );

      case RUNNING -> List.of(
          new ItemTemplate(
              "Cinto Corrida + Garrafa",
              "Cinto leve com garrafa pequena para hidratação.",
              "Salomon", "Pulse Belt", "One Size",
              1.00, 2.50,
              List.of("running belt", "hydration belt running")
          ),
          new ItemTemplate(
              "Relógio GPS (treino)",
              "Relógio com GPS e métricas básicas de corrida.",
              "Garmin", "Forerunner", "One Size",
              4.00, 9.00,
              List.of("garmin running watch", "gps running watch")
          )
      );

      case ATHLETICS -> List.of(
          new ItemTemplate(
              "Barreiras Treino (2x)",
              "Barreiras ajustáveis para treino de técnica e velocidade.",
              "Generic", "Training Hurdles", "Adjustable",
              2.00, 4.50,
              List.of("training hurdles", "athletics hurdles")
          ),
          new ItemTemplate(
              "Dardo Treino",
              "Dardo de treino para iniciação, equilibrado e resistente.",
              "Nordic", "Javelin Trainer", "600g",
              2.50, 5.50,
              List.of("javelin", "athletics javelin")
          )
      );

      case GYMNASTICS -> List.of(
          new ItemTemplate(
              "Anéis Ginástica (par)",
              "Anéis com fitas ajustáveis para treino em casa/ginásio.",
              "Generic", "Gym Rings", "Adjustable",
              2.00, 4.50,
              List.of("gymnastic rings", "rings workout")
          ),
          new ItemTemplate(
              "Tapete Ginástica",
              "Tapete dobrável para exercícios de solo e alongamentos.",
              "Generic", "Folding Mat", "Standard",
              2.00, 4.50,
              List.of("gymnastics mat", "exercise mat")
          )
      );

      case DANCE -> List.of(
          new ItemTemplate(
              "Sapatilhas Dança (ballet) 38",
              "Sapatilhas de ballet confortáveis para treino.",
              "Capezio", "Ballet Slipper", "38",
              1.00, 2.80,
              List.of("ballet shoes", "dance shoes ballet")
          )
      );

      case SKATEBOARDING -> List.of(
          new ItemTemplate(
              "Skateboard Completo 8.0",
              "Skate completo para street, trucks e rodas em bom estado.",
              "Santa Cruz", "Complete 8.0", "8.0",
              3.00, 6.50,
              List.of("skateboard", "skateboard street")
          ),
          new ItemTemplate(
              "Proteções (joelho/cotovelo)",
              "Kit de proteções para skate, ajuste confortável.",
              "Triple Eight", "Pad Set", "M",
              1.50, 3.50,
              List.of("skate pads", "knee elbow pads skate")
          )
      );

      case OTHER -> List.of(
          new ItemTemplate(
              "Mala Desportiva 40L",
              "Mala 40L para transportar equipamento; fechos reforçados.",
              "Adidas", "Locker 40L", "40L",
              1.00, 3.00,
              List.of("sports bag", "duffel bag")
          )
      );
    };
  }


  private void addImages(Equipment equipment, List<String> keywords) {
    List<String> pool = new ArrayList<>();


    for (String kw : keywords) {
      pool.addAll(wikimediaPoolForKeyword(kw));
    }


    if (pool.isEmpty()) {
      pool.addAll(wikimediaFallbackPool());
    }

    // de-dup + shuffle
    pool = new ArrayList<>(new LinkedHashSet<>(pool));
    Collections.shuffle(pool, rnd);

    int n = 1 + rnd.nextInt(3); // 1–3 images
    for (int i = 0; i < n && i < pool.size(); i++) {
      EquipmentImage img = new EquipmentImage();
      img.setImageUrl(pool.get(i));
      img.setCover(i == 0);
      img.setSortIndex(i);
      equipment.addImage(img);
    }
  }


  /* =========================
     RANDOMIZATION HELPERS
     ========================= */
  private District randomDistrict() {
    District[] all = District.values();
    return all[rnd.nextInt(all.length)];
  }

  private Long randomOwnerId1to10() {
    return 1L + rnd.nextInt(10);
  }

  private EquipmentCondition pickCondition() {
    EquipmentCondition[] all = EquipmentCondition.values();
    return all[rnd.nextInt(all.length)];
  }

  // only between AVAILABLE, MAINTENANCE, UNAVAILABLE, RETIRED
  //"mostly available"
  private EquipmentAvailability pickAvailabilityMostlyAvailable() {
    int roll = rnd.nextInt(100);
    if (roll < 75) return EquipmentAvailability.AVAILABLE;
    if (roll < 85) return EquipmentAvailability.MAINTENANCE;
    if (roll < 95) return EquipmentAvailability.UNAVAILABLE;
    return EquipmentAvailability.RETIRED;
  }

  private BigDecimal randomRate(double min, double max) {
    double v = min + (max - min) * rnd.nextDouble();
    return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP);
  }


    private List<String> wikimediaPoolForKeyword(String keyword) {
    String k = keyword == null ? "" : keyword.toLowerCase(Locale.ROOT);

       // ---------- FOOTBALL ----------
    if (k.contains("football ball") || k.contains("soccer ball")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Adidas_Tango_Espa%C3%B1a.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Football_iu_1996.jpg"
      );
    }
    if (k.contains("soccer cleats") || k.contains("football boots")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Football_boot.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/AdidasEtruscoBoot.jpg"
      );
    }
    if (k.contains("goalkeeper gloves")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Football_goalkeeper_gloves_Select_34.jpg"
      );
    }
     if (k.contains("futsal ball")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Adidas_Telstar_18_Futsal_at_the_2018_YOG_Futsal_draw.jpg"
      );
    }

    // ---------- BASKETBALL ----------
    if (k.contains("basketball hoop") || k.contains("basketball rim") || k.contains("hoop")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Basketball_hoop.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Lifetime_Elite_Basketball_hoop.jpg"
      );
    }
    if (k.equals("basketball") || k.contains("basketball ball")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Basketball.png",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Basketball_02.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Spalding-Platinum-ZKPro.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Molten_GL7.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Wilson_Solution.jpg"
      );
    }

    // ---------- TENNIS ----------
    if (k.contains("tennis racket") || k.contains("tennis racquet")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Tennis_racket.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Tennis_Racket_and_Balls.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Racquetball-racquet-and-bal.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Bentley_Fortissimo.png"
      );
    }
    if (k.contains("tennis balls") || k.contains("tennis ball can")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Tennis_ball_01.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Tennis_ball_closeup.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Tennis_Ball.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Closeup_of_a_tennis_ball_(2).jpg"
      );
    }

    // ---------- BASEBALL ----------
    if (k.contains("baseball glove") || k.contains("baseball mitt")) {
      return List.of(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Rolin.jpg"
      );
    }
    if (k.contains("baseball bat")) {
      return List.of(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Baseball_bat_1.jpg"
      );
    }

    // ---------- VOLLEYBALL ----------
    if (k.contains("volleyball net")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Volleyball_net.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Volleyball_net_on_Skegness_Beach_-_geograph.org.uk_-_3800125.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Volleyball_net_Hyvink%C3%A4%C3%A4.jpg"
      );
    }
    if (k.contains("volleyball") || k.contains("volleyball ball")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Volleyball_ball.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Volleyball.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Beach_volleyball_ball.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Minivolley_ball.jpg"
      );
    }

    // ---------- GOLF ----------
    if (k.contains("golf bag")) {
      return List.of(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Golf_Club_Head_Covers.jpg",
        "https://commons.wikimedia.org/wiki/Special:FilePath/Golf_bag_and_clubs.jpg"
      );
    }
    if (k.contains("golf clubs") || k.contains("golf club set")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Golf_clubs.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Golf_club.jpg"
      );
    }

    // ---------- PADEL ----------
    if (k.contains("padel racket") || k.contains("padel racquet")) {
      return List.of(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Padel_rackets_and_balls.jpg"
      );
    }
    if (k.contains("padel balls")) {
      return List.of(
        "https://commons.wikimedia.org/wiki/Special:FilePath/D%C3%ADa_de_padel_(4387262971).jpg"
      );
    }

    // ---------- SWIMMING ----------
    if (k.contains("swimming goggles") || k.contains("goggles swimming")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Swim_goggles.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Pool_Goggles_(Unsplash).jpg"
      );
    }
    if (k.contains("kickboard")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Swimming_kick_board.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Schlori_Schwimmkissen_und_Schwimmbrett_1.jpg"
      );
    }

    // ---------- SURFING ----------
    if (k.contains("surfboard")) {
      return List.of(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Rescue_surfboard,_Killahoey_Strand_-_geograph.org.uk_-_901180.jpg"
      );
    }
    if (k.contains("wetsuit")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Wetsuit.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Wetsuit_a.jpg"
      );
    }

    // ---------- CAMPING ----------
    if (k.contains("camping tent") || k.contains("tent camping")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Tent.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Tent_camping.jpg"
      );
    }
    if (k.contains("sleeping bag")) {
      return List.of(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Nomad,_OutDoor_2018,_Friedrichshafen_(1X7A0320).jpg",
        "https://commons.wikimedia.org/wiki/Special:FilePath/Sleeping_bag,_Raw_-_geograph.org.uk_-_3580574.jpg"
      );
    }

    // ---------- HIKING ----------
    if (k.contains("trekking poles") || k.contains("hiking poles")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Trekking_poles.jpg"
      );
    }
    if (k.contains("hiking backpack") || k.contains("backpack hiking")) {
      return List.of(
        "https://commons.wikimedia.org/wiki/Special:FilePath/A_backpack_with_trekking_poles_and_shoes.jpg"
      );
    }

    // ---------- CLIMBING ----------
    if (k.contains("climbing harness")) {
      return List.of(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Sport_Climbing_Equipment.jpg",
        "https://commons.wikimedia.org/wiki/Special:FilePath/Petzl_Harness.jpg"
      );
    }
    if (k.contains("climbing helmet")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Climbing_helmet.jpg"
      );
    }

    // ---------- GYM / FITNESS ----------
    if (k.contains("kettlebell")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Kettlebells.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Competition_kettlebell_16_kilo.jpg"
      );
    }
    if (k.contains("dumbbells")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Dumbbell.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Colorful_pile_of_dumbbells_at_the_gym.jpg"
      );
    }
    if (k.contains("yoga mat")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Yoga_mat.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/014Aa._%D0%A7%D0%B5%D1%85%D0%BE%D0%BB_%D0%B8%D0%B7_%D1%82%D0%B5%D0%BA%D1%81%D1%82%D0%B8%D0%BB%D1%8F_%D0%B4%D0%BB%D1%8F_%D0%BA%D0%BE%D0%B2%D1%80%D0%B8%D0%BA%D0%B0_(2).jpg"
      );
    }
    if (k.contains("yoga block")) {
      return List.of(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Cork_yoga_blocks.jpg"
      );
    }
    if (k.contains("pilates ball") || k.contains("exercise ball")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Exercise_ball.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Dirty_exercise_ball.jpg"
      );
    }
    if (k.contains("resistance band") || k.contains("exercise band")) {
      return List.of(
         "https://commons.wikimedia.org/wiki/Special:FilePath/Resistance_Band_(cropped).jpg"
      );
    }
    if (k.contains("jump rope") || k.contains("speed rope")) {
      return List.of(
        "https://commons.wikimedia.org/wiki/Special:FilePath/SpeedRope.jpg"
      );
    }
    if (k.contains("medicine ball") || k.contains("wall ball")) {
      return List.of(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Medicine_Ball_2_2017-01-13.jpg"
      );
    }

    // ---------- CARDIO ----------
    if (k.contains("heart rate")) {
      return List.of(
         "https://commons.wikimedia.org/wiki/Special:FilePath/Polar_Heart_Rate_Monitor.jpg"
      );
    }
    if (k.contains("aerobic step") || k.contains("step platform")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Step_platform.jpg"
      );
    }

    // ---------- CYCLING ----------
    if (k.contains("helmet") && (k.contains("bike") || k.contains("cycling") || k.contains("mtb") || k.contains("bmx"))) {
      return List.of(
         "https://commons.wikimedia.org/wiki/Special:FilePath/Casque_v%C3%A9lo_de_course.jpg"
      );
    }
    if (k.contains("bike pump") || k.contains("floor pump")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Bicycle_pump.jpg",
          "https://commons.wikimedia.org/wiki/Special:FilePath/Bike_pump.jpg"
      );
    }
    if (k.contains("cycling sunglasses") || k.contains("bike sunglasses")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Sports_sunglasses.jpg"
      );
    }
    if (k.contains("cycling shoes") || k.contains("road cycling shoes")) {
      return List.of(
         "https://commons.wikimedia.org/wiki/Special:FilePath/DMT_Vega_Cycling_Shoe.jpg"
      );
    }
    if (k.contains("hydration backpack") || k.contains("camelbak")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Hydration_pack.jpg"
      );
    }
    if (k.contains("gloves") && (k.contains("bmx") || k.contains("mountain") || k.contains("bike"))) {
      return List.of(
        "https://commons.wikimedia.org/wiki/Special:FilePath/BMX_glove_-_top.jpg"
      );
    }

    // ---------- BOXING / MARTIAL ARTS / WRESTLING ----------
    if (k.contains("boxing gloves")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Boxing_gloves.jpg"
      );
    }
    if (k.contains("punching bag") || k.contains("boxing bag")) {
      return List.of(
         "https://commons.wikimedia.org/wiki/Special:FilePath/Boxsack_01.jpg",
         "https://commons.wikimedia.org/wiki/Special:FilePath/Boxsack_02.jpg"
      );
    }

    if (k.contains("mma gloves")) {
      return List.of(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Osaka_Fight_Gear_Pro_MMA_Gloves.jpg"
      );
    }
    if (k.contains("wrestling shoes")) {
      return List.of(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Asics_wrestling_shoes.jpg"
      );
    }

    // ---------- RUNNING / ATHLETICS ----------
    if (k.contains("running belt") || k.contains("hydration belt")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Running_belt.jpg"
      );
    }
    if (k.contains("gps running watch") || k.contains("garmin")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/I_Don%27t_Leave_Home_Without_Them_(6967224219).jpg"
      );
    }
    if (k.contains("training hurdles") || k.contains("hurdles")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Hurdle_on_athletic_track.jpg"
      );
    }
    if (k.contains("javelin")) {
      return List.of(
          "https://commons.wikimedia.org/wiki/Special:FilePath/Javelin_throw.jpg"
      );
    }

    // ---------- GYMNASTICS ----------
    if (k.contains("gymnastic rings") || k.contains("rings workout")) {
      return List.of(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Gymnastic_rings_20190613.jpg"
      );
    }
    if (k.contains("gymnastics mat") || k.contains("exercise mat")) {
      return List.of(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Bilfen_Atasehir_cimnastik_IMG465.jpg"
      );
    }

    // ---------- DANCE ----------
    if (k.contains("ballet shoes") || k.contains("dance shoes")) {
      return List.of(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Ballerinas_(Weiss).jpg"
      );
    }

    // ---------- SKATEBOARDING ----------
    if (k.contains("skateboard")) {
      return List.of(
         "https://commons.wikimedia.org/wiki/Special:FilePath/Skateboard_upside.jpg",
         "https://commons.wikimedia.org/wiki/Special:FilePath/Skateboard_backside.jpg"
      );
    }
    if (k.contains("skate pads") || k.contains("knee elbow")) {
      return List.of(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Skateistan_pads.png"
      );
    }

    // ---------- GENERIC ----------
    if (k.contains("sports bag") || k.contains("duffel")) {
      return List.of(
        "https://commons.wikimedia.org/wiki/Special:FilePath/QWSTION_SIMPLE-HOLDALL_RAW-BLEND-LEATHER_FRONT.jpg"
      );
    }

    return List.of();
  }

  private List<String> wikimediaFallbackPool() {
    return List.of(
        "https://commons.wikimedia.org/wiki/Special:FilePath/Exercise_equipment.jpg"
    );
  }


  /* =========================
     TEMPLATE RECORD
     ========================= */
  private static class ItemTemplate {
    final String name;
    final String description;
    final String brand;
    final String model;
    final String size;
    final double minRate;
    final double maxRate;
    final List<String> imageKeywords;

    ItemTemplate(
        String name,
        String description,
        String brand,
        String model,
        String size,
        double minRate,
        double maxRate,
        List<String> imageKeywords
    ) {
      this.name = name;
      this.description = description;
      this.brand = brand;
      this.model = model;
      this.size = size;
      this.minRate = minRate;
      this.maxRate = maxRate;
      this.imageKeywords = imageKeywords;
    }
  }
}
