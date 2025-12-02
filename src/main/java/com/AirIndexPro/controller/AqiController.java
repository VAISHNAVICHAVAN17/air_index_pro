package com.AirIndexPro.controller;

import com.AirIndexPro.model.AqiResponse;
import com.AirIndexPro.service.AqiService;

import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class AqiController {

    @Autowired
    private AqiService aqiService;

    public static class AqiBand {
        public final int min, max;
        public final String label, color, healthImpact, precaution;
        public AqiBand(int min, int max, String label, String color, String healthImpact, String precaution) {
            this.min = min;
            this.max = max;
            this.label = label;
            this.color = color;
            this.healthImpact = healthImpact;
            this.precaution = precaution;
        }
    }

    private static final List<AqiBand> AQI_BANDS = List.of(
        new AqiBand(0, 50, "Good", "#21cc7a",
            "Air quality is considered satisfactory, and air pollution poses little or no risk.",
            "None."),
        new AqiBand(51, 100, "Moderate", "#f7e600",
            "Air quality is acceptable; however, for some pollutants there may be a moderate health concern for a very small number of people.",
            "Sensitive individuals should limit prolonged outdoor exertion."),
        new AqiBand(101, 150, "Unhealthy for Sensitive Groups", "#ff9933",
            "Members of sensitive groups may experience health effects. The general public is not likely to be affected.",
            "Sensitive groups, children, and people with respiratory disease, such as asthma, should limit prolonged outdoor exertion."),
        new AqiBand(151, 200, "Unhealthy", "#ff3333",
            "Everyone may begin to experience health effects; members of sensitive groups may experience more serious effects.",
            "Everyone, especially sensitive groups, should limit prolonged outdoor exertion."),
        new AqiBand(201, 300, "Very Unhealthy", "#990099",
            "Health warnings of emergency conditions. The entire population is more likely to be affected.",
            "Everyone should avoid prolonged outdoor exertion."),
        new AqiBand(301, 500, "Hazardous", "#7e0023",
            "Health alert: everyone may experience more serious health effects.",
            "Everyone should avoid all outdoor exertion.")
    );

    private static final Map<String, String> POLLUTANT_LABELS = Map.ofEntries(
        Map.entry("pm25", "PM2.5 (Fine particles, µg/m³)"),
        Map.entry("pm10", "PM10 (Coarse particles, µg/m³)"),
        Map.entry("no2", "NO₂ (Nitrogen dioxide, µg/m³)"),
        Map.entry("so2", "SO₂ (Sulfur dioxide, µg/m³)"),
        Map.entry("o3", "O₃ (Ozone, µg/m³)"),
        Map.entry("co", "CO (Carbon monoxide, mg/m³)"),
        Map.entry("t", "Temperature (°C)"),
        Map.entry("p", "Pressure (hPa)"),
        Map.entry("dew", "Dew Point (°C)"),
        Map.entry("h", "Humidity (%)"),
        Map.entry("w", "Wind (m/s)"),
        Map.entry("wd", "Wind Direction (°)")
    );

    private static final Map<String, String> POLLUTANT_EXPLANATIONS = Map.ofEntries(
        Map.entry("pm25", "PM2.5 are very fine particles (smaller than 2.5 micrometers). Can penetrate deep into the lungs and enter the bloodstream, causing respiratory or heart problems especially for sensitive people."),
        Map.entry("pm10", "PM10 are coarse dust particles (smaller than 10 micrometers). They irritate eyes, nose, and throat and increase the risk of respiratory diseases."),
        Map.entry("o3", "Ozone at ground level is unhealthy and can trigger asthma, chest pain, coughing, and throat irritation."),
        Map.entry("no2", "Nitrogen Dioxide is a gas from combustion processes that inflames airways, worsens asthma, and reduces lung function."),
        Map.entry("so2", "Sulfur Dioxide forms mainly from burning fossil fuels and can irritate the respiratory system and trigger asthma."),
        Map.entry("co", "Carbon Monoxide is a colorless, odorless gas from incomplete combustion that reduces oxygen delivery and is dangerous for people with heart conditions.")
    );

    private static AqiBand getAqiBand(int aqi) {
        for (AqiBand b : AQI_BANDS) {
            if (aqi >= b.min && aqi <= b.max) return b;
        }
        return null;
    }

    // --- Risk classification for individual pollutants ---
    private static String classifyRisk(String key, double v) {
        switch (key) {
            case "pm25": // µg/m³
                if (v > 150) return "Very High (Severe risk)";
                if (v > 75)  return "High (Unhealthy)";
                if (v > 35)  return "Moderate";
                return "Low";
            case "pm10":
                if (v > 250) return "Very High (Severe risk)";
                if (v > 150) return "High (Unhealthy)";
                if (v > 80)  return "Moderate";
                return "Low";
            case "no2":
                if (v > 200) return "Very High";
                if (v > 100) return "High";
                if (v > 40)  return "Moderate";
                return "Low";
            case "so2":
                if (v > 350) return "Very High";
                if (v > 125) return "High";
                if (v > 40)  return "Moderate";
                return "Low";
            case "o3":
                if (v > 180) return "Very High";
                if (v > 120) return "High";
                if (v > 60)  return "Moderate";
                return "Low";
            case "co": // mg/m³
                if (v > 15) return "Very High";
                if (v > 10) return "High";
                if (v > 4)  return "Moderate";
                return "Low";
            default:
                // unknown pollutant – no risk scale defined
                return "";
        }
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("aqiBands", AQI_BANDS);
        model.addAttribute("pollutantLabels", POLLUTANT_LABELS);
        model.addAttribute("pollutantExplanations", POLLUTANT_EXPLANATIONS);
        return "index";
    }

    @PostMapping("/search")
    public String search(@RequestParam("city") String city, Model model) {
        try {
            AqiResponse response = aqiService.fetchAQI(city);
            AqiBand band = getAqiBand(response.getAqi());

            model.addAttribute("aqiBand", band != null ? band.label : "Unknown");
            model.addAttribute("aqiBandColor", band != null ? band.color : "#888");
            model.addAttribute("aqiBandImpact", band != null ? band.healthImpact : "");
            model.addAttribute("aqiBandPrecaution", band != null ? band.precaution : "");
            model.addAttribute("aqi", response);
            model.addAttribute("aqiStatus", response.getAqiStatus());
            model.addAttribute("city", city);

            Map<String, String> riskByPollutant = new HashMap<>();
            List<String> highRiskPollutants = new ArrayList<>();

            if (response.getPollutantLevels() != null) {
                response.getPollutantLevels().forEach((k, val) -> {
                    if (val != null) {
                        String risk = classifyRisk(k, val);
                        if (!risk.isEmpty()) {
                            riskByPollutant.put(k, risk);
                            if (risk.startsWith("Very High") || risk.startsWith("High")) {
                                highRiskPollutants.add(k);
                            }
                        }
                    }
                });
            }

            System.out.println("DEBUG riskByPollutant: " + riskByPollutant);
            System.out.println("DEBUG highRiskPollutants: " + highRiskPollutants);

            model.addAttribute("riskByPollutant", riskByPollutant);
            model.addAttribute("highRiskPollutants", highRiskPollutants);

        } catch (Exception e) {
            model.addAttribute("error",
                "We are sorry, can't retrieve AQI data for this city as of now. Please search for a nearby metro city.");
            model.addAttribute("city", city);
        }

        model.addAttribute("pollutantLabels", POLLUTANT_LABELS);
        model.addAttribute("pollutantExplanations", POLLUTANT_EXPLANATIONS);
        model.addAttribute("aqiBands", AQI_BANDS);
        return "index";
    }

    @GetMapping("/search-suggest")
    @ResponseBody
    public List<String> suggest(@RequestParam("keyword") String keyword) {
        return aqiService.suggestCities(keyword);
    }
}
