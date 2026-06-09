package ua.ies.movinfo.entities;




import java.util.HashSet;
import java.util.Set;

//import java.util.concurrent.ThreadLocalRandom;

import javax.persistence.*;



@Entity
@Table(name = "genres", schema = "movinfo")

public class Genres {

	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
	private int genreId;
    

    @JoinColumn(name = "genreName", nullable = false, unique = true)
    private String genreName;
	

    //user
    @ManyToMany(mappedBy = "favGenres")
    private Set<User> favedBy = new HashSet<User>();


    //movie
    @ManyToMany(mappedBy = "movieGenres")
    private Set<Movie> moviesInGenre = new HashSet<Movie>();


    
    public Genres(){
        
    };

    public Genres(int genreId, String genreName, Set<User> favedBy, Set<Movie> moviesInGenre) {
        this.genreId = genreId;
        this.genreName = genreName;
        this.favedBy = favedBy;
        this.moviesInGenre = moviesInGenre;
    }

    //getters and setters
    
    



    public int getGenreId() {
        return genreId;
    }


    public void setGenreId(int genreId) {
        this.genreId = genreId;
    }


    public String getGenreName() {
        return genreName;
    }


    public void setGenreName(String genreName) {
        this.genreName = genreName;
    }


    public Set<User> getFavedBy() {
        return favedBy;
    }


    public void setFavedBy(Set<User> favedBy) {
        this.favedBy = favedBy;
    }


    public Set<Movie> getMoviesInGenre() {
        return moviesInGenre;
    }


    public void setMoviesInGenre(Set<Movie> moviesInGenre) {
        this.moviesInGenre = moviesInGenre;
    }



    
}
   
