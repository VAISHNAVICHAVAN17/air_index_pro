package com.AirIndexPro.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import com.AirIndexPro.model.AqiResponse;
import com.AirIndexPro.service.AqiService;

@RestController
@RequestMapping("/api/aqi")
public class AqiRestController {

    @Autowired
    private AqiService aqiService;

    @GetMapping
    public AqiResponse getAqi(@RequestParam("city") String city) {
        return aqiService.fetchAQI(city);
    }
}
