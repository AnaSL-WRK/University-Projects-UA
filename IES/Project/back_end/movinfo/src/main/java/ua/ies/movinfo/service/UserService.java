package ua.ies.movinfo.service;

import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;


import ua.ies.movinfo.repositories.UserRepository;
import ua.ies.movinfo.login.*;
import ua.ies.movinfo.entities.*;

@Service
public class UserService {

    @Autowired
    private UserRepository repository;


    //POST
    public ApiResponse signUp(SignUpDto userDto) {
        User user = new User();
        user.setUsername(userDto.getUsername());
        user.setEmail(userDto.getEmail());
        user.setPassword(userDto.getPassword());  //PasswordEncoder.encode(userDto.getPassword()) //we dont want to encrypt in order to access random generated user
        repository.save(user);

        if (validateSignUp(userDto)==false){
            return new ApiResponse(400, "This user already exists in our database", null) ;
        }
        else{
             return new ApiResponse(201, "User Created", userDto);
        }
    }

    private boolean validateSignUp(SignUpDto userDto) {
            
            if (!(userDto.getEmail().contains("@") && userDto.getPassword().length()>=8 && repository.getUserByUsername(userDto.getUsername())==null)){
                return false;
            }
            else{
                return true;
            }
        }

    
    public ApiResponse login(LoginDto loginDto) {
        User user = repository.getUserByUsername(loginDto.getUsername());

        if(user == null) {
            throw new RuntimeException("User does not exist in our database.");
        }

        if(!user.getPassword().equals(loginDto.getPassword())){
            throw new RuntimeException("Password mismatch.");
        }
        return new ApiResponse(200, "Login success", null) ;

    }

   public User saveFavGenres(User user, Set<Genres> genrelist){
        User existingUser = repository.getUserByUsername(user.getUsername());
        existingUser.setFavGenres(genrelist);
    return repository.save(existingUser);
   }


   public User saveOscar(User user, Movie movieId){
        User existingUser = repository.getUserByUsername(user.getUsername());
        existingUser.addOscar(movieId);
    return repository.save(existingUser);
    }

    public User saveSeenMovie(User user, Movie movieId){
        User existingUser = repository.getUserByUsername(user.getUsername());
        existingUser.addSeenMovie(movieId);
    return repository.save(existingUser);
    }

}
