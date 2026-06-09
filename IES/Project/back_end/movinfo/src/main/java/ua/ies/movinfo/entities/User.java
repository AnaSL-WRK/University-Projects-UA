package ua.ies.movinfo.entities;


import java.util.HashSet;
import java.util.Set;

import javax.persistence.*;



@Entity
@Table(name = "users", schema = "movinfo")

public class User {

	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
	private int id;

	@Column(name = "username", nullable = false, unique = true)
    private  String username;

    @Column(name = "email", nullable = false , unique = true)
    private  String email;

    @Column(name = "password", nullable = false)
    private  String password;

    
    //genre
    @ManyToMany
    @JoinTable(name = "favGenres", 
                 joinColumns = @JoinColumn(name = "userid"), 
                 inverseJoinColumns = @JoinColumn(name = "genreid"))
                private Set<Genres> favGenres = new HashSet<Genres>();
 

    //movie (seen)
    @ManyToMany
    @JoinTable(name = "seenMovies", 
                 joinColumns = @JoinColumn(name = "userid"), 
                 inverseJoinColumns = @JoinColumn(name = "movieid"))
            private Set<Movie> seenMovies = new HashSet<Movie>();


     //movie (oscar)
    @ManyToMany
    @JoinTable(name = "givenOscar", 
                 joinColumns = @JoinColumn(name = "userid"), 
                 inverseJoinColumns = @JoinColumn(name = "movieid"))
            private Set<Movie> givenOscar = new HashSet<Movie>();
 

    
    public User(){

    };


    
    public User(int id, String username, String email, String password, Set<Genres> favGenres, Set<Movie> seenMovies,
            Set<Movie> givenOscar) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.password = password;
        this.favGenres = favGenres;
        this.seenMovies = seenMovies;
        this.givenOscar = givenOscar;
    }




    public int getId() {
        return id;
    }


    public void setId(int id) {
        this.id = id;
    }


    public String getUsername() {
        return username;
    }


    public void setUsername(String username) {
        this.username = username;
    }


    public String getEmail() {
        return email;
    }


    public void setEmail(String email) {
        this.email = email;
    }


    public String getPassword() {
        return password;
    }


    public void setPassword(String password) {
        this.password = password;
    }


    public Set<Genres> getFavGenres() {
        return favGenres;
    }


    public void setFavGenres(Set<Genres> favGenres) {
        this.favGenres = favGenres;
    }



    public Set<Movie> getSeenMovies() {
        return seenMovies;
    }


    public void setSeenMovies(Set<Movie> seenMovies) {
        this.seenMovies = seenMovies;
    }


    public Set<Movie> getOscaredMovie() {
        return givenOscar;
    }




    //adding to list
    public void addSeenMovie(Movie movie) {
        this.seenMovies.add(movie);
    }

    public void addOscar(Movie movie) {
        this.givenOscar.add(movie);
    }


    
}
   


   

