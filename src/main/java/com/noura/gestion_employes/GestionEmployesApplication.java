package com.noura.gestion_employes;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
@SpringBootApplication
public class GestionEmployesApplication {
	public static void main(String[] args) {
		SpringApplication.run(GestionEmployesApplication.class, args);
                 System.out.println("=========================================");
                 System.out.println(" Gestion d'employés demarre : http://localhost:8080/");
                 System.out.println("=========================================");
	} 
}