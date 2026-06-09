package ua.ies.movinfo.entities;


import java.util.HashSet;
import java.util.Set;

import javax.persistence.*;


@Entity
@Table(name = "actors", schema = "movinfo")
public class Actor {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int actorId;

    @Column(name = "actorName", nullable = false)
    private String actorName;


    //movie (starred in)
    @ManyToMany(mappedBy = "actorsInMovie")
    private Set<Movie> staredMovies = new HashSet<Movie>();
 
    public Actor(){
        
    };


    public Actor(int actorId, String actorName, Set<Movie> staredMovies) {
        this.actorId = actorId;
        this.actorName = actorName;
        this.staredMovies = staredMovies;
    }


    //getters and setters
    public int getActorId() {
        return actorId;
    }


    public void setActorId(int actorId) {
        this.actorId = actorId;
    }


    public String getActorName() {
        return actorName;
    }


    public void setActorName(String actorName) {
        this.actorName = actorName;
    }


    public Set<Movie> getStaredMovies() {
        return staredMovies;
    }


    public void setStaredMovies(Set<Movie> staredMovies) {
        this.staredMovies = staredMovies;
    }


    //no need to add to list (its set)
    

    
}
