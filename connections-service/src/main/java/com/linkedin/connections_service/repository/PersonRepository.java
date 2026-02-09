package com.linkedin.connections_service.repository;

import com.linkedin.connections_service.entity.Person;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PersonRepository extends Neo4jRepository<Person,Long> {
    Optional<Person> getByName(String name);

    @Query("MATCH (a:PERSON) -[:CONNECTED_TO]- (b:PERSON)" +
            " WHERE a.userId = $userId" +
            " RETURN DISTINCT b")
    List<Person> getFirstDegreeConnections(Long userId);

    @Query("MATCH (a:PERSON) -[:CONNECTED_TO]-(b:PERSON) -[:CONNECTED_TO]- (c:PERSON)" +
            " WHERE NOT (a) -[:CONNECTED_TO] -> (c)" +
            " AND a.userId=$userId" +
            " RETURN DISTINCT c")
    List<Person> getSecondDegreeConnections(Long userId);
}
