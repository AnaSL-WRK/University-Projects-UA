package ua.tqs.tocanet.sportequipmentrenting.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/geo")
public class GeoProxyController {

    private static final String GEOAPI = "https://json.geoapi.pt";
    private final RestTemplate rest = new RestTemplate();

    @GetMapping("/distritos")
    public ResponseEntity<?> distritos() {
        try {
            var res = rest.getForEntity(GEOAPI + "/distritos", String.class);
            return ResponseEntity.status(res.getStatusCode()).body(res.getBody());
        } catch (RestClientException e) {
            return ResponseEntity.status(502).body("Erro ao consultar distritos");
        }
    }

    @GetMapping("/municipios/{distrito}")
    public ResponseEntity<?> municipios(@PathVariable String distrito) {
        try {
            String enc = URLEncoder.encode(distrito, StandardCharsets.UTF_8);
            var res = rest.getForEntity(GEOAPI + "/municipios/" + enc, String.class);
            return ResponseEntity.status(res.getStatusCode()).body(res.getBody());
        } catch (RestClientException e) {
            return ResponseEntity.status(502).body("Erro ao consultar municípios");
        }
    }
}
