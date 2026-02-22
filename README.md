# 🚀 Microservices Setup Notes

---

This is LinkedIn clone for Backend written in microservice architecture which covers lots of advanced topics like:
- discovery-server
- open feign
- api-gateway
- filters
- authentication using JWT
- Kafka for message queues using pub-sub model
- docker for build environment. 

### Application Structure
```
LinkedinApp/
 ├── Api-gateway
 ├── connections-service
 ├── discovery-service
 ├── notification-service
 ├── posts-service
 ├── user-service
 ├── docker-compose.yml
 └── README.md
```

### Internal file Structure for a service

```
posts-service/
│
├── README.md                     ← Service overview (VERY important)
├── HELP.md
├── Dockerfile
├── pom.xml
├── src/
│   ├── main/
│   │   ├── java/com/linkedin/posts_service/
│   │   │   ├── auth/
│   │   │   ├── client/
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── entity/
│   │   │   ├── event/
│   │   │   ├── exceptions/
│   │   │   ├── repository/
│   │   │   ├── service/
│   │   │   └── PostsServiceApplication.java
│   │   │
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── application.properties
│   │      
│   └── test/
│
└── target/
```

### Tech stacks used

- Spring Boot
- Spring Cloud
- Eureka
- API Gateway
- JWT
- Kafka
- Docker

## 1️⃣ Setting up Eureka Server (Discovery Service)

### Create Project
- Create a Maven project named **`discovery-service`**
- Install dependency: **Eureka Server**

### Update `application.properties`
```properties
spring.application.name=discovery-service
server.port=8761
eureka.client.register-with-eureka=false
eureka.client.fetch-registry=false
```

### Enable Eureka Server
```java
@EnableEurekaServer
@SpringBootApplication
public class DiscoveryServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(DiscoveryServiceApplication.class, args);
    }
}
```

---

## 2️⃣ Setting up Eureka Client (For Other Services)

### Add eureka client Dependencies
```xml
<spring-cloud.version>2025.1.0</spring-cloud.version>

<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
</dependency>

<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-dependencies</artifactId>
            <version>${spring-cloud.version}</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

### Update `application.properties`
```properties
eureka.client.service-url.defaultZone=http://localhost:8761/eureka
```

---

## 3️⃣ Creating API Gateway

##### Setting up Routes in API Gateway
Carefully create your routes file, because it won't work if you miss any indentation and change any character.
```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: user-service
          uri: lb://USER-SERVICE
          predicates:
            - Path=/api/v1/users/**
          filters:
            - StripPrefix=2

        - id: posts-service
          uri: lb://POSTS-SERVICE
          predicates:
            - Path=/api/v1/posts/**
          filters:
            - StripPrefix=2
```

---

## 4️⃣ Setting up Custom Filters in API Gateway

### 1. Basic Filter Structure

This is barebone structure for any custom filter. You just need extend your custom filter from AbstractGatewayFitlerFactory<> and Add your config file name here. Rest of the overridden methods can be setup using intellij shortcuts 
```java
public class AuthenticationFilter extends AbstractGatewayFilterFactory<AuthenticationFilter.Config> {

    public AuthenticationFilter() {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            return chain.filter(exchange);
        };
    }

    public static class Config {}
}
```

### 2. Add Filter in Gateway Route

Add your custom filter under filters.

```yaml
- id: posts-service
  uri: lb://POSTS-SERVICE
  predicates:
    - Path=/api/v1/posts/**
  filters:
    - name=AuthenticationFilter
    - StripPrefix=2
```

---

## 5️⃣ Authentication Filter Example (JWT)
```java
public GatewayFilter apply(Config config) {
    return (exchange, chain) -> {
        log.info("Login request: {}", exchange.getRequest().getURI());

        final String tokenHeader = exchange.getRequest().getHeaders().getFirst("Authorization");

        if (tokenHeader == null || !tokenHeader.startsWith("Bearer")) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        final String token = tokenHeader.split("Bearer ")[1];

        String userId = jwtService.getUserIdFromToken(token);

        ServerWebExchange modifiedExchange = exchange
                .mutate()
                .request(r -> r.header("X-User-Id", userId))
                .build();

        return chain.filter(modifiedExchange);
    };
}
```

---

## 6️⃣ User Context Holder

User context holder can be used so that we don't have to define our getUserIdFromToken logic everytime at everyplace. User context holder works in coordination with Interceptor Handler
```java
public class UserContextHolder {
    private static final ThreadLocal<Long> currentUserId = new ThreadLocal<>();

    public static Long getCurrentUserId() {
        return currentUserId.get();
    }

    static void setCurrentUserId(Long userId) {
        currentUserId.set(userId);
    }

    static void clear() {
        currentUserId.remove();
    }
}
```

---

## 7️⃣ User Interceptor
```java
@Component
public class UserInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) {

        String userId = request.getHeader("X-User-Id");
        if (userId != null) {
            UserContextHolder.setCurrentUserId(Long.valueOf(userId));
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request,
                                HttpServletResponse response,
                                Object handler,
                                Exception ex) {
        UserContextHolder.clear();
    }
}
```

---

## 8️⃣ Register Interceptor
```java
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private UserInterceptor userInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(userInterceptor);
    }
}
```

---

## 9️⃣ OpenFeign Setup

Open Feign client can be used to make requests to other microservices without setting up routes

##### 1. Add openfeign dependency
```xml
<dependency>
  <groupId>org.springframework.cloud</groupId>
  <artifactId>spring-cloud-starter-openfeign</artifactId>
</dependency>
```

##### 2. Enable Feign client using annotation in main class
It should be enable to let our microservice know that we are going to use feign client and interceptor will also works fine then.
```java
@SpringBootApplication
@EnableFeignClients
public class NotificationServiceApplication {
	public static void main(String[] args) {
		SpringApplication.run(NotificationServiceApplication.class, args);
	}
}
```

##### 3. Make request to other microservices using @FeignClient

This is where we make our api requests to other microservices services. Create a clone of PersonDto in the microservice in you are returning this from here.
```java
@FeignClient(name = "connections-service", path = "/connections")
public interface ConnectionsClient {

    @GetMapping("/first-degree")
    List<PersonDto> getFirstConnections();
}
```

---

## 🔐 JWT Service

It needs various dependency to write logic for JWT.

##### Add dependencies

```xml
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-api</artifactId>
    <version>0.12.6</version>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-impl</artifactId>
    <version>0.12.6</version>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-jackson</artifactId>
    <version>0.12.6</version>
    <scope>runtime</scope>
</dependency>
```

##### Write jwt logic

`generateAccessToken` is used during login. We can use `getUserIdFromToken` to get current user if our jwt token is set in authorization header. This is generally used in API gateway to intercept our all request and provide authentication to other microservices.

**(We mostly used `userContextHolder` instead of `getUserIdFromToken` to get current user).**

```java
@Service
public class JwtService {

  @Value("${jwt.secretKey}")
  private String jwtSecretKey;

  private SecretKey getSecretKey() {
      return Keys.hmacShaKeyFor(jwtSecretKey.getBytes(StandardCharsets.UTF_8));
  }

  public String generateAccessToken(User user) {
      return Jwts.builder()
              .subject(user.getId().toString())
              .claim("email", user.getEmail())
              .issuedAt(new Date())
              .expiration(new Date(System.currentTimeMillis() + 1000*60*10))
              .signWith(getSecretKey())
              .compact();
  }

  public Long getUserIdFromToken(String token) {
      Claims claims = Jwts.parser()
              .verifyWith(getSecretKey())
              .build()
              .parseSignedClaims(token)
              .getPayload();
      return Long.valueOf(claims.getSubject());
  }
}
```

---

## 🔔 Setting up Kafka for Producer and consumer


##### Add Kafka Dependency
```xml
<dependency>
  <groupId>org.springframework.kafka</groupId>
  <artifactId>spring-kafka</artifactId>
</dependency>
```

### Logic for Producer service

##### 1. Add appropriate Topics to each service

Create topics for each service of which you want put the messages in message queue of kafka

```java
@Configuration
public class KafkaTopicConfig {

  @Bean
  public NewTopic postCreatedTopic(){
      return new NewTopic("post-created-topic", 3, (short) 1);
  }

  @Bean
  public NewTopic postLikedTopic(){
      return new NewTopic("post-liked-topic", 3, (short) 1);
  }
}
```

##### 2. Setup serialization of Producer Config for each service yml file

It is barebone of kafka in order to send message to cluster.

```yaml
spring:
  kafka:
    bootstrap-servers: localhost:9092
    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JsonSerializer
```

##### 3. Create Event Class

This helps to reveal the information in message to consumer.
```java
@Data
@Builder
public class PostCreatedEvent {
  Long creatorId;
  Long postId;
  String content;
}
```

##### 4. Send Event to clusters using KakfaTemplate

This is the last to send message to cluster where you have created your topics. i.e. putting the message in message queue.

```java
private final KafkaTemplate<Long, PostCreatedEvent> kafkaTemplate;

PostCreatedEvent event = PostCreatedEvent.builder()
        .postId(savedPost.getId())
        .creatorId(userId)
        .content(savedPost.getContent())
        .build();

kafkaTemplate.send("post-created-topic", event);
```

### Logic for Consumer Service

Create a separate service for handling all the consuming part of messages like Notification service.

##### 1. Adding Same events as Producer
Same Events are required to be added in consumer logic. Most importantly, it should have same absolute reference path as in producer event class. E.g.

```shell
posts_service/event
- PostCreatedEvent.java
- PostLikedEvent.java
```

##### 2. Create a listening Endpoint

Create a directory consumer in notification-service to write all your consumer listening logic for different topics created in different services.

```java
@Service
@Slf4j
@RequiredArgsConstructor
public class PostsServiceConsumer {
    private final ConnectionsClient connectionsClient;
    private final NotificationRepository notificationRepository;
    private final SendNotification sendNotification;

    @KafkaListener(topics = "post-created-topic")
    public void handlePostCreated(PostCreatedEvent postCreatedEvent){
        log.info("Sending Notifications: handlePostCreated: {}",postCreatedEvent);
        List<PersonDto> connections = connectionsClient.getFirstConnections(postCreatedEvent.getCreatorId());

        for(PersonDto connection: connections){
            sendNotification.send(connection.getUserId(), "Your connection "+postCreatedEvent.getCreatorId() + " has just created a post. Check it out");
        }
    }

    @KafkaListener(topics = "post-liked-topic")
    public void handlePostLiked(PostLikedEvent postLikedEvent){
        log.info("Sending Notifications: handleLikedPost: {}",postLikedEvent);
        String message = String.format("Your post %d is liked by %d", postLikedEvent.getPostId(), postLikedEvent.getLikedByUserId());

        sendNotification.send(postLikedEvent.getCreatorId(),message);
    }
}
```


## 🔔Setup Docker environment

#### 1. Start docker engine
Your docker desktop engine should be up and running while using docker.

#### 2. Create docker image of each microservice

Create docker file for each service separately.

```dockerfile
FROM maven:3.9.4-eclipse-temurin-21-alpine

WORKDIR /app

COPY .mvn/ .mvn
COPY mvnw pom.xml ./
RUN ./mvnw dependency:go-offline

COPY src ./src

CMD ["./mvnw", "spring-boot:run"]
```

##### 3. Run docker file
Run docker file to create and publish image to docker hub or use locally so that we can find our whole application from one single place using docker-compose.

`docker build -t my-image-name:tag-version .`

convention: your_user_id/applicationName/serviceName:tag

`docker build -t gkunal05/linkedin/api-gateway:v0.0.1 .`

##### 4. Create one docker-compose.yml file for whole application in root directory

This is barebone structure for any docker-compose file.
```yml
services:

networks:

volumes:
```

This is an instance of how to add images of your services and create containers out of them, assign networks and volumes.

Use `docker-compose up` command to run docker-compose file.

```yml
services:
    notification-db:
    image: postgres #find on internet
    container_name: notification-db
    environment: # set variables from application.properties file
      - POSTGRES_DB=linkedinNotificationsDB
      - POSTGRES_USER=postgres
      - POSTGRES_PASSWORD=Cre8urw@y
    networks:
      - linkedin-network
    volumes:
      - notification-db-data:/var/lib/postgresql/data


  discovery-service:
    image: gkunal05/linkedin-app/discovery-service # same name used during image creation
    container_name: discovery-service
    networks:
      - linkedin-network
    ports: #enable port-forwarding to expose your container
      - "8761:8761"

  notification-service:
    image: gkunal05/linkedin-app/notification-service
    container_name: notification-service
    networks:
      - linkedin-network
    depends_on: # list services whose continer should run first in order to run this container of this service
      - discovery-service
      - notification-db
      - kafka

networks:
  linkedin-network:

volumes:
  kafka_data:
  notification-db-data:
  posts-db-data:
  user-db-data:
  connections-db-data:
```


---
