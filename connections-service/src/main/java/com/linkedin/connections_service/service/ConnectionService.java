package com.linkedin.connections_service.service;

import com.linkedin.connections_service.auth.UserContextHolder;
import com.linkedin.connections_service.entity.Person;
import com.linkedin.connections_service.event.AcceptConnectionRequestEvent;
import com.linkedin.connections_service.event.SendConnectionRequestEvent;
import com.linkedin.connections_service.repository.PersonRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConnectionService {
    private final PersonRepository personRepository;
    private final KafkaTemplate<Long, SendConnectionRequestEvent> sendConnectionKafkaTemplate;
    private final KafkaTemplate<Long, AcceptConnectionRequestEvent> acceptConnectionKafkaTemplate;

    public List<Person> getFirstDegreeConnections(Long userId){
        log.info("Getting first degree connections for user with userId: {}",userId);

        return personRepository.getFirstDegreeConnections(userId);
    }

    public List<Person> getSecondDegreeConnections(Long userId){
        log.info("Getting second degree connections for user with userId: {}",userId);

        return personRepository.getSecondDegreeConnections(userId);
    }

    public Boolean sendConnectionRequest(Long receiverId){
        Long senderId = UserContextHolder.getCurrentUserId();
        log.info("Trying to send connection request. sender: {}, receiver: {}",senderId, receiverId);
        
        if(Objects.equals(senderId, receiverId)){
            throw new RuntimeException("Both sender and receiver id are same");
        }

        boolean alreadySentRequests = personRepository.connectionRequestExists(senderId,receiverId);

        if(alreadySentRequests){
            throw new RuntimeException("Connection request already exists, cannot send again");
        }

        boolean alreadyConnected = personRepository.alreadyConnected(senderId,receiverId);

        if(alreadyConnected){
            throw new RuntimeException("Already connected users, cannot send connection request again.");
        }

        personRepository.addConnectionRequest(senderId,receiverId);
        log.info("Successfully sent the connection request. Sender: {}, Receiver: {}", senderId, receiverId);

        SendConnectionRequestEvent sendConnectionRequestEvent = SendConnectionRequestEvent.builder()
                .senderId(senderId)
                .receiverId(receiverId)
                .build();

        sendConnectionKafkaTemplate.send("send-connection-request-topic", sendConnectionRequestEvent);
        return true;
    }

    public Boolean acceptConnectionRequest(Long senderId) {
        Long receiverId = UserContextHolder.getCurrentUserId();
        boolean requestExists = personRepository.connectionRequestExists(senderId,receiverId);

        if(!requestExists){
            throw new RuntimeException("Connection request doesn't exists, cannot accept");
        }

        personRepository.acceptConnectionRequest(senderId,receiverId);
        log.info("successfully accepted the connection request. sender: {}, receiver: {}", senderId, receiverId);

        AcceptConnectionRequestEvent acceptConnectionRequestEvent = AcceptConnectionRequestEvent.builder()
                .senderId(senderId)
                .receiverId(receiverId)
                .build();

        acceptConnectionKafkaTemplate.send("accept-connection-request-topic", acceptConnectionRequestEvent);
        return true;
    }

    public Boolean rejectConnectionRequest(Long senderId) {
        Long receiverId = UserContextHolder.getCurrentUserId();
        boolean requestExists = personRepository.connectionRequestExists(senderId,receiverId);

        if(!requestExists){
            throw new RuntimeException("Connection request doesn't exists, cannot reject");
        }

        personRepository.rejectConnectionRequest(senderId,receiverId);
        return true;
    }
}
