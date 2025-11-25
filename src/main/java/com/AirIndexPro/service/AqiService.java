package com.AirIndexPro.service;

import com.AirIndexPro.model.AqiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.ResponseEntity;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import java.util.Map;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class AqiService {

    @Value("${aqi.api.token}")
    private String apiToken;

    @Value("${aqi.api.baseurl}")
    private String baseUrl;

    private final Cache<String, AqiResponse> cache = CacheBuilder.newBuilder()
        .maximumSize(100)
        .expireAfterWrite(10, TimeUnit.MINUTES)
        .build();

    public AqiResponse fetchAQI(String city) {
        String cityKey = city.trim().toLowerCase();
        AqiResponse cached = cache.getIfPresent(cityKey);
        if (cached != null) return cached;

        String fullUrl = baseUrl + cityKey + "/?token=" + apiToken;
        RestTemplate restTemplate = new RestTemplate();
        ResponseEntity<Map> resp = restTemplate.getForEntity(fullUrl, Map.class);

        if (!"ok".equals(resp.getBody().get("status"))) {
            throw new RuntimeException("City not found or AQI error");
        }

        Map data = (Map) resp.getBody().get("data");
        Map cityMap = (Map) data.get("city");
        Map timeMap = (Map) data.get("time");

        AqiResponse res = new AqiResponse();
        res.setCityName(cityMap.get("name").toString());
        res.setAqi(Integer.parseInt(data.get("aqi").toString()));
        res.setDominantPollutant(data.get("dominentpol").toString());
        res.setLastUpdated(timeMap.get("s").toString());

        // Extract geo coordinates for map display
        Object geoObj = cityMap.get("geo");
        if (geoObj instanceof List && ((List)geoObj).size() == 2) {
            List geo = (List) geoObj;
            try {
                res.setLatitude(Double.parseDouble(geo.get(0).toString()));
                res.setLongitude(Double.parseDouble(geo.get(1).toString()));
            } catch (Exception ex) {
                res.setLatitude(0.0);
                res.setLongitude(0.0);
            }
        } else {
            res.setLatitude(0.0);
            res.setLongitude(0.0);
        }

     // ------------ FIXED BLOCK: only numeric values for pollutants -------------
        Map<String, Object> iaqi = (Map) data.get("iaqi");
        Map<String, Double> pollutants = new HashMap<>();
        for (Map.Entry<String, Object> entry : iaqi.entrySet()) {
            String key = entry.getKey();
            Map<String, Object> valueMap = (Map<String, Object>) entry.getValue();
            Object vObj = valueMap.get("v");
            if (vObj != null) {
                try {
                    pollutants.put(key, Double.parseDouble(vObj.toString()));
                } catch (Exception ignored) {}
            }
        }
        // === ADD THIS LINE RIGHT HERE ===
        System.out.println("DEBUG pollutantLevels: " + pollutants);
        // ================================

        res.setPollutantLevels(pollutants);
        // -------------------------------------------------------------------------

        cache.put(cityKey, res);
        return res;
    }
    
    public List<String> suggestCities(String keyword) {
        // ...your unchanged suggestion code...
        return List.of(); // placeholder for brevity
    }
}
