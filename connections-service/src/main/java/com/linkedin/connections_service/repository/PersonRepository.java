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

    @Query("MATCH (personA:person) -[:CONNECTED_TO]- (personB:person)" +
            " WHERE personA.userId = $userId" +
            " RETURN personB")
    List<Person> getFirstDegreeConnections(Long userId);

    @Query("MATCH (personA:person) -[:CONNECTED_TO]-(personB:person) -[:CONNECTED_TO]- (personC:person)" +
            "WHERE NOT (personA) -[:CONNECTED_TO] -> (personC)" +
            "RETURN personC")
    List<Person> getSecondDegreeConnections(Long userId);
}
