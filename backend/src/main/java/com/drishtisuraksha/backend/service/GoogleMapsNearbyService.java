package com.drishtisuraksha.backend.service;

import com.drishtisuraksha.backend.enums.EmergencyContactCategory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.*;

/**
 * Integrates with Google Maps Places Nearby Search API (using GOOGLE_MAPS_API_KEY env var)
 * to locate nearby Police, Hospital/Ambulance, and Fire Station facilities around an incident.
 */
@Service
public class GoogleMapsNearbyService {

    @Value("${drishti.google-maps.api-key:}")
    private String googleMapsApiKey;

    public String buildGoogleMapsLocationUrl(BigDecimal latitude, BigDecimal longitude) {
        if (latitude == null || longitude == null) {
            return null;
        }
        return "https://www.google.com/maps?q=" + latitude.toPlainString() + "," + longitude.toPlainString();
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> findNearbyEmergencyServices(
            BigDecimal latitude,
            BigDecimal longitude,
            EmergencyContactCategory category,
            int radiusMeters
    ) {
        String placeType = mapCategoryToPlaceType(category);
        String incidentMapsUrl = buildGoogleMapsLocationUrl(latitude, longitude);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("category", category.name());
        result.put("placeType", placeType);
        result.put("incidentLocationUrl", incidentMapsUrl);

        if (googleMapsApiKey == null || googleMapsApiKey.isBlank()) {
            result.put("configured", false);
            result.put("message", "GOOGLE_MAPS_API_KEY is not configured. Set the environment variable to fetch live nearby facilities.");
            result.put("results", List.of());
            return result;
        }

        try {
            int boundedRadius = Math.max(500, Math.min(radiusMeters, 20000));
            RestClient client = RestClient.create("https://maps.googleapis.com");
            Map<String, Object> apiResp = client.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/maps/api/place/nearbysearch/json")
                            .queryParam("location", latitude.toPlainString() + "," + longitude.toPlainString())
                            .queryParam("radius", boundedRadius)
                            .queryParam("type", placeType)
                            .queryParam("key", googleMapsApiKey.trim())
                            .build())
                    .retrieve()
                    .body(Map.class);

            String status = apiResp != null && apiResp.get("status") != null ? String.valueOf(apiResp.get("status")) : "UNKNOWN";
            List<Map<String, Object>> rawList = apiResp != null && apiResp.get("results") instanceof List<?> list
                    ? (List<Map<String, Object>>) list
                    : List.of();

            List<Map<String, Object>> places = new ArrayList<>();
            for (int i = 0; i < Math.min(5, rawList.size()); i++) {
                Map<String, Object> item = rawList.get(i);
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("name", item.get("name"));
                entry.put("vicinity", item.get("vicinity"));
                entry.put("placeId", item.get("place_id"));

                Object geomObj = item.get("geometry");
                if (geomObj instanceof Map<?, ?> geom && geom.get("location") instanceof Map<?, ?> loc) {
                    Object latObj = loc.get("lat");
                    Object lngObj = loc.get("lng");
                    entry.put("latitude", latObj);
                    entry.put("longitude", lngObj);
                    if (latObj != null && lngObj != null) {
                        entry.put("googleMapsUrl", "https://www.google.com/maps?q=" + latObj + "," + lngObj);
                    }
                }
                places.add(entry);
            }

            result.put("configured", true);
            result.put("status", status);
            result.put("results", places);
            if (!"OK".equalsIgnoreCase(status) && !"ZERO_RESULTS".equalsIgnoreCase(status)) {
                result.put("message", apiResp != null && apiResp.get("error_message") != null
                        ? String.valueOf(apiResp.get("error_message"))
                        : "Google Places API returned status: " + status);
            }
            return result;
        } catch (Exception ex) {
            result.put("configured", true);
            result.put("status", "ERROR");
            result.put("message", "Failed to query Google Maps Places API: " + ex.getClass().getSimpleName());
            result.put("results", List.of());
            return result;
        }
    }

    private String mapCategoryToPlaceType(EmergencyContactCategory category) {
        return switch (category) {
            case POLICE -> "police";
            case AMBULANCE -> "hospital";
            case FIRE_SERVICE -> "fire_station";
        };
    }
}
