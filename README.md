# Gestion des employés

Application web de gestion des dossiers des employés, développée avec **Spring Boot**, **Thymeleaf** et **SQL Server**.

Elle permet de suivre les employés en attente de validation, d'ajouter un employé avec ses enfants et ses expériences professionnelles, de valider ou supprimer un dossier, et de consulter un tableau de bord statistique.

---

## Fonctionnalités

| Module | Description |
|---|---|
| **Authentification** | Connexion par formulaire (Spring Security), mots de passe chiffrés en BCrypt, comptes stockés dans la table `UTILISATEUR`. |
| **Menu principal** | Page d'accueil donnant accès aux différents écrans. |
| **Employés en attente** | Liste paginée avec filtres (service, qualification, date d'embauche, statut) et recherche par nom / prénom. |
| **Ajout d'un employé** | Formulaire complet : informations personnelles, contact, enfants et expériences. Le matricule est généré automatiquement (`EMP0001`, `EMP0002`, ...). |
| **Détails / modification** | Consultation et modification d'un dossier, avec ses enfants et ses expériences. |
| **Validation / suppression** | Passage d'un dossier au statut *Validé*, ou suppression (avec ses enfants et expériences). |
| **Tableau de bord** | Cartes statistiques et graphiques (Chart.js) : répartition hommes / femmes, par service, par qualification et par nombre d'enfants. |

---

## Technologies

- Java 17
- Spring Boot 3.3 (Web, Data JPA, Security, Thymeleaf)
- Hibernate / JPA
- Microsoft SQL Server
- Maven
- Chart.js (graphiques côté vue)

---

## Architecture

Le projet suit une **architecture en couches** (MVC) :

```
Navigateur ──► Controller ──► Service ──► Repository ──► Base SQL Server
                  │              │
                  ▼              ▼
             Vue Thymeleaf    Model (entités JPA)
```

- **Controller** : reçoit les requêtes HTTP, appelle les services et choisit la vue. Aucun accès direct à la base.
- **Service** : contient toute la logique métier (règles, transactions, statistiques).
- **Repository** : accès aux données via Spring Data JPA.
- **Model** : entités JPA correspondant aux tables de la base.

### Arborescence

```
projet-gestion-employes/
├── pom.xml                                  # Dépendances Maven
├── README.md
└── src/
    ├── main/
    │   ├── java/com/noura/gestion_employes/
    │   │   ├── GestionEmployesApplication.java   # Point d'entrée (main)
    │   │   │
    │   │   ├── config/                           # Configuration
    │   │   │   ├── SecurityConfig.java           #   Règles de sécurité, login/logout
    │   │   │   └── DataInitializer.java          #   Crée le compte admin au 1er démarrage
    │   │   │
    │   │   ├── controller/                       # Couche présentation (MVC)
    │   │   │   ├── LoginController.java          #   /login
    │   │   │   ├── DashboardController.java      #   /, /menu, /tableau-de-bord
    │   │   │   └── EmployeController.java        #   /employes-en-attente/**
    │   │   │
    │   │   ├── service/                          # Couche métier
    │   │   │   ├── EmployeService.java           #   Recherche, création, validation, suppression
    │   │   │   ├── EnfantService.java            #   Enfants d'un employé
    │   │   │   ├── ExperienceService.java        #   Expériences d'un employé
    │   │   │   ├── StatistiqueService.java       #   Cartes et graphiques du tableau de bord
    │   │   │   └── CustomUserDetailsService.java #   Chargement des utilisateurs (Spring Security)
    │   │   │
    │   │   ├── repository/                       # Couche d'accès aux données
    │   │   │   ├── EmployeRepository.java
    │   │   │   ├── EnfantRepository.java
    │   │   │   ├── ExperienceRepository.java
    │   │   │   └── UtilisateurRepository.java
    │   │   │
    │   │   ├── model/                            # Entités JPA
    │   │   │   ├── Employe.java                  #   Table EMPLOYER_UNITE
    │   │   │   ├── Enfant.java                   #   Table ENFANT_UNITE (clé composite)
    │   │   │   ├── Experience.java               #   Table EXPERIENCE_UNITE
    │   │   │   ├── Utilisateur.java              #   Table UTILISATEUR
    │   │   │   └── StatutEmploye.java            #   Enum : NOUVEAU, EN_COURS, EN_ATTENTE, VALIDE, REJETE
    │   │   │
    │   │   ├── dto/
    │   │   │   └── SerieDonnees.java             # Données (labels + valeurs) pour les graphiques
    │   │   │
    │   │   ├── mapper/
    │   │   │   └── FormulaireEmployeMapper.java  # Formulaire HTML ──► objets Enfant / Experience
    │   │   │
    │   │   └── exception/
    │   │       ├── RessourceIntrouvableException.java
    │   │       └── GlobalExceptionHandler.java   # Gestion centralisée des erreurs
    │   │
    │   └── resources/
    │       ├── application.properties            # Configuration (BDD, port, admin)
    │       ├── templates/                        # Vues Thymeleaf (.html)
    │       └── static/                           # CSS, JS, images
    │
    └── test/java/com/noura/gestion_employes/     # Tests unitaires (JUnit 5)
```

---

## Base de données

Base SQL Server **`Stage`**. Tables principales :

| Table | Entité | Clé primaire | Contenu |
|---|---|---|---|
| `EMPLOYER_UNITE` | `Employe` | `MATEMP` | Informations de l'employé (identité, CIN, CNSS, contact, service, qualification, statut du dossier) |
| `ENFANT_UNITE` | `Enfant` | `MATEMP` + `NOMENF` | Enfants de l'employé |
| `EXPERIENCE_UNITE` | `Experience` | `ID_EXP` | Expériences professionnelles antérieures |
| `UTILISATEUR` | `Utilisateur` | `id` | Comptes de connexion (rôles `ROLE_ADMIN`, `ROLE_RH`, `ROLE_EMPLOYE`) |

Les tables `ENFANT_UNITE` et `EXPERIENCE_UNITE` sont reliées à l'employé par la colonne `MATEMP`.

---

## Installation et lancement

### Prérequis

- JDK 17 ou plus
- Maven 3.8+ (ou l'IDE : NetBeans, IntelliJ, Eclipse)
- SQL Server avec une base nommée `Stage`

### 1. Cloner le projet

```bash
git clone https://github.com/nourayengui/projet-gestion-employes.git
cd projet-gestion-employes
```

### 2. Configurer la base de données

Modifier `src/main/resources/application.properties`, ou définir les variables d'environnement :

```bash
DB_URL=jdbc:sqlserver://localhost:1433;databaseName=Stage;encrypt=true;trustServerCertificate=true
DB_USERNAME=sa
DB_PASSWORD=votre_mot_de_passe
```

### 3. Lancer l'application

```bash
mvn spring-boot:run
```

Puis ouvrir **http://localhost:8080/**

### 4. Se connecter

Au premier démarrage, si aucun utilisateur n'existe, un compte administrateur est créé automatiquement :

- Identifiant : `admin`
- Mot de passe : `admin123`

> Ces valeurs se changent dans `application.properties` (`app.admin.username` / `app.admin.password`). Pensez à changer le mot de passe en production.

---

## Principales routes

| Méthode | URL | Description |
|---|---|---|
| GET | `/login` | Page de connexion |
| GET | `/` ou `/menu` | Menu principal |
| GET | `/tableau-de-bord` | Tableau de bord statistique |
| GET | `/employes-en-attente` | Liste filtrée et paginée |
| GET / POST | `/employes-en-attente/ajouter` | Formulaire d'ajout / enregistrement |
| GET / POST | `/employes-en-attente/{matEmp}` | Détails / modification |
| POST | `/employes-en-attente/{matEmp}/valider` | Valider le dossier |
| POST | `/employes-en-attente/{matEmp}/supprimer` | Supprimer l'employé |
| POST | `/logout` | Déconnexion |

---

## Tests

```bash
mvn test
```

---

## Auteur

**Noura Yengui**
