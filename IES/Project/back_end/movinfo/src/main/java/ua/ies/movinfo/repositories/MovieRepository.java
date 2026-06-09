package ua.ies.movinfo.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import ua.ies.movinfo.entities.Movie;



@Repository

   
public interface MovieRepository extends JpaRepository<Movie, Integer>{

    @Query(value="SELECT movie_id FROM movinfo.movies ORDER BY RAND() LIMIT 1",nativeQuery = true)
    public int getRandomMovieId();

    @Query(value="SELECT poster FROM movinfo.movies WHERE movie_id= ?1",nativeQuery = true)
    public String getPosterfromId(int movieid);
}
