package ua.ies.movinfo.controller;


import ua.ies.movinfo.entities.*;
import ua.ies.movinfo.repositories.MovieRepository;

import javax.swing.ImageIcon;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;
import org.springframework.beans.factory.annotation.Value;




@RestController
@RequestMapping("/movie")
public class MovieController {

    @Value("${api.key}")
    private String apiKey;

    @Autowired
    private MovieRepository repository;
    private RestTemplate restTemplate;

    @RequestMapping("/{movieId}")
    public Movie getMovieInfo(@PathVariable("movieId") int movieId) {
        Movie movie = restTemplate.getForObject("https://api.themoviedb.org/3/movie/" + movieId + "?api_key=" +  apiKey, Movie.class);
        return new Movie(movieId, movie.getTitle(), movie.getReleaseDate(), movie.getDuration() , movie.getAgeRestriction(), movie.getSinopse());
 
    }
    
    @RequestMapping("")
    public Movie randomMoviePoster() {
        int movieid = repository.getRandomMovieId();
        String posterlink = repository.getPosterfromId(movieid);
        ImageIcon poster = restTemplate.getForObject("https://image.tmdb.org/t/p/w500/" + posterlink, ImageIcon.class);
        return new Movie(movieid,poster);
    }

}
