package ua.ies.movinfo.entities;



import java.util.HashSet;
import java.util.Set;

import javax.persistence.*;
import javax.swing.ImageIcon;

import com.fasterxml.jackson.annotation.JsonProperty;


@Entity
@Table(name = "movies", schema = "movinfo")

public class Movie {

	@Id
    @JsonProperty("id")
	private int movieId;

    @JsonProperty("title")
	@Column(name = "movieName", nullable = false)
    private  String movieName;

    @JsonProperty("poster")
	@Column(name = "poster", nullable = false)
    private  String posterLink;

    @JsonProperty("release_date")
    @Column(name = "releaseDate", nullable = false)
    private String releaseDate;

    
    @Column(name = "movieDuration", nullable = false) //mins
    private  Long movieDuration;
    
    @JsonProperty("adult")
    @Column(name = "ageRestriction", nullable = false)
    private  String ageRestriction;
       
    @Column(name = "sinopse")
    private  String sinopse;

    private ImageIcon poster;

    //user (seen)
    @ManyToMany(mappedBy = "seenMovies")
    private Set<User> seenBy = new HashSet<User>();


    
    //user (oscar)

    @ManyToMany(mappedBy = "givenOscar")
    private Set<User> oscaredBy = new HashSet<User>();


    //cast (actors)
    @ManyToMany
        @JoinTable(
                name = "cast", 
                joinColumns = @JoinColumn(name = "movieId"), 
                inverseJoinColumns = @JoinColumn(name = "actorId"))
        private Set<Actor> actorsInMovie = new HashSet<Actor>();
        

    //genres
    @ManyToMany
        @JoinTable(
            name = "movieGenres", 
            joinColumns = @JoinColumn(name = "movieId"), 
            inverseJoinColumns = @JoinColumn(name = "genreId"))
        private Set<Genres> movieGenres = new HashSet<Genres>();


    

    public Movie(){

	}

	public Movie(int id, String title, String releaseDate, Long duration, String ageRestriction, String sinopse ) {

        this.movieId = id;
        this.movieName = title;
        this.releaseDate = releaseDate;
        this.movieDuration = duration;
        this.ageRestriction = ageRestriction;
        this.sinopse = sinopse;

        

	}
    public Movie(int id, ImageIcon poster){
        this.movieId = id;
        this.poster = poster;
    }


    //getters and setters 
    public int getMovieId() {
        return movieId;
    }

    public void setMovieId(int movieId) {
        this.movieId = movieId;
    }

    public String getTitle() {
        return movieName;
    }

    public void setMovieName(String movieName) {
        this.movieName = movieName;
    }

    public String getReleaseDate() {
        return releaseDate;
    }

    public void setReleaseDate(String releaseDate) {
        this.releaseDate = releaseDate;
    }

    public Long getDuration() {
        return movieDuration;
    }

    public void setMovieDuration(Long movieDuration) {
        this.movieDuration = movieDuration;
    }

    public String getAgeRestriction() {
        return ageRestriction;
    }

    public void setAgeRestriction(String ageRestriction) {
        this.ageRestriction = ageRestriction;
    }

    public String getSinopse() {
        return sinopse;
    }

    public void setSinopse(String sinopse) {
        this.sinopse = sinopse;
    }

    public Set<User> getSeenBy() {
        return seenBy;
    }

    public void setSeenBy(Set<User> seenBy) {
        this.seenBy = seenBy;
    }

    public Set<User> getOscaredBy() {
        return oscaredBy;
    }

    public void setOscaredBy(Set<User> oscaredBy) {
        this.oscaredBy = oscaredBy;
    }

    public Set<Actor> getActorsInMovie() {
        return actorsInMovie;
    }

    public void setActorsInMovie(Set<Actor> actorsInMovie) {
        this.actorsInMovie = actorsInMovie;
    }

    public Set<Genres> getMovieGenres() {
        return movieGenres;
    }

    public void setMovieGenres(Set<Genres> movieGenres) {
        this.movieGenres = movieGenres;
    }

    public String getPosterLink() {
        return posterLink;
    }

    public void setPosterLink(String posterLink) {
        this.posterLink = posterLink;
    }

    public ImageIcon getPoster() {
        return poster;
    }

    public void setPoster(ImageIcon poster) {
        this.poster = poster;
    }

    
    


}
   

