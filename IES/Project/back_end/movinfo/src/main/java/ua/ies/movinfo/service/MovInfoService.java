package ua.ies.movinfo.service;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import ua.ies.movinfo.repositories.MovieRepository;
import ua.ies.movinfo.entities.*;

@Service
public class MovInfoService {

    @Autowired
    private MovieRepository repository;
    private RestTemplate restTemplate;


    }


