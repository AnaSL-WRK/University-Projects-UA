package ua.ies.movinfo.controller;


import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


import ua.ies.movinfo.entities.*;
import ua.ies.movinfo.login.*;
import ua.ies.movinfo.service.ApiResponse;
import ua.ies.movinfo.service.UserService;



@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserService userService;

    //GET

    //POST
    @PostMapping("/signup")
    public ApiResponse signUp(@RequestBody SignUpDto signUpDto){
        return userService.signUp(signUpDto);
    }

    @PostMapping("/login")
    public ApiResponse login(@RequestBody LoginDto loginDto){
        return userService.login(loginDto);
    }
 
    @PostMapping("/genres")
    public User saveFavGenres(@RequestBody User username, Set<Genres> genrelist){
        return userService.saveFavGenres(username,genrelist);
    }

/////////// posso adicionar id ao mapping,
    @PostMapping("/oscar")
    public User addOscarToUser(@RequestBody User username, Movie movieId){
        return userService.saveOscar(username,movieId);
    }

    @PostMapping("/seenMovie")
    public User addSeenMovieToUser(@RequestBody User username, Movie movieId){
        return userService.saveSeenMovie(username,movieId);
    }

}
