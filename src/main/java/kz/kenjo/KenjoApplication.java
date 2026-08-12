package kz.kenjo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class KenjoApplication {

  public static void main(String[] args) {
    SpringApplication.run(KenjoApplication.class, args);
  }
}
