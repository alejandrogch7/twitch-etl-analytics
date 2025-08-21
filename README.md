# 🎮 Twitch ETL Analytics

ETL (Extract, Transform, Load) project that consumes the Twitch API and loads relevant data into a PostgreSQL database. Built with Spring Boot to feed an application that displays information for users wanting to start a Twitch channel and become streamers.

## 🚀 Features

- **Real-time Data Extraction**: Pull data from Twitch API in real-time
- **Database Storage**: Store collected data in PostgreSQL
- **Streamer Rankings**: Rank streamers by followers and viewers
- **Search Functionality**: Search for streamers and games
- **Web Interface**: Visualize data through a web dashboard
- **Scheduled Updates**: Automatic ETL jobs for fresh data

## 🛠️ Technologies

- **Spring Boot** (Web, JPA, PostgreSQL, WebFlux)
- **PostgreSQL** - Relational database
- **Twitch API Helix** - Official Twitch API
- **Maven** - Dependency management
- **Thymeleaf** - Server-side templating engine
- **HTML/CSS** - Frontend interface
- **Lombok** - Reduce boilerplate code

## ⚙️ Architecture

```
src/main/java/com/twitchproject/twitch_etl/
├── controller/          # REST Controllers & View Controllers
├── service/             # Business logic & API services
├── repository/          # Data access objects
├── model/              # JPA Entities
├── dto/                # Data Transfer Objects
└── TwitchEtlApplication.java # Main application class
```

## 📦 Data Model

### Main Entities:
- **Streamer**: Twitch channel information (broadcaster details)
- **Stream**: Live stream information (current broadcasts)
- **Game**: Game/category information from Twitch

## 🎯 Key Endpoints

### API Endpoints
```
GET  /api/streams/live                          # Get live streams
GET  /api/streams/top                            # Get top streams
GET  /api/streamers/search?query={name}          # Search streamers
GET  /api/streamers/ranking/viewers              # Streamer ranking by viewers
GET  /api/streamers/ranking/followers            # Streamer ranking by followers
GET  /api/streamers/ranking/followers-global    # Global follower ranking
GET  /api/games/search?query={game}              # Search games
GET  /api/channels/{broadcaster_id}              # Channel details
```

### Web Interface
```
GET  /                                      # Homepage
GET  /ranking/followers                     # Followers ranking page
GET  /ranking/viewers                       # Viewers ranking page
GET  /search                                # Streamer search page
GET  /streamer/{id}                         # Streamer detail page
```

## 🚀 Installation

### Prerequisites
- Java 17+
- Maven 3.8+
- PostgreSQL 12+
- Twitch Developer Account

### Environment Variables
Create a `.env` file with your credentials:
```env
# Twitch API Credentials
TWITCH_CLIENT_ID=your_twitch_client_id
TWITCH_CLIENT_SECRET=your_twitch_client_secret
TWITCH_REDIRECT_URI=http://localhost/callback

# Database Configuration
DB_URL=jdbc:postgresql://localhost:5432/twitchdb
DB_USERNAME=your_db_username
DB_PASSWORD=your_db_password
```

### Setup Steps
```bash
# Clone the repository
git clone https://github.com/yourusername/twitch-etl-analytics.git
cd twitch-etl-analytics

# Configure environment variables
# Create .env file with your credentials

# Start PostgreSQL database
# Create database: twitchdb

# Build the project
./mvnw clean package

# Run the application
./mvnw spring-boot:run
```

## 🗃️ Database Setup

1. Install PostgreSQL
2. Create database:
```sql
CREATE DATABASE twitchdb;
CREATE USER twitchuser WITH PASSWORD 'twitchpass';
GRANT ALL PRIVILEGES ON DATABASE twitchdb TO twitchuser;
```

3. Tables are automatically created by Hibernate on first run

## 🧪 Usage

### Starting the Application
```bash
# Run with Maven
./mvnw spring-boot:run

# Or run the JAR file
java -jar target/twitch-etl-0.0.1-SNAPSHOT.jar
```

### Access the Application
- **Web Interface**: http://localhost:8080
- **API Documentation**: http://localhost:8080/swagger-ui.html (if configured)

## 📊 Core Functionality

### 1. ETL Process
- Extracts data from Twitch API endpoints
- Transforms data into application entities
- Loads data into PostgreSQL database
- Handles API rate limiting and error recovery

### 2. Data Collection
- **Live Streams**: Current broadcasting streams
- **Streamer Info**: Channel details and statistics
- **Game Categories**: Popular games on Twitch
- **Follower Counts**: Historical follower data

### 3. Rankings & Analytics
- **Follower Rankings**: Top channels by total followers
- **Viewer Rankings**: Currently popular live streams
- **Game Popularity**: Trending games and categories
- **Search Results**: Relevant streamer matches

## 🔒 Security

### Credential Management
- Uses environment variables for sensitive data
- Never stores credentials in source code
- .gitignore prevents accidental exposure
- Secure token handling for Twitch API

### Best Practices
- Secure storage of Twitch OAuth tokens
- Proper error handling for API failures
- Input validation for search queries
- Protection against injection attacks

## 📈 Scheduled Jobs

The application includes automated ETL processes:
- **Hourly Updates**: Refresh stream data
- **Daily Updates**: Update streamer information
- **Weekly Updates**: Comprehensive data refresh

## 📄 License

This project is licensed under the MIT License - see the [LICENSE.md](LICENSE.md) file for details.

## 👥 Authors

**AlexDev** - [@alejandrogch7](https://github.com/alejandrogch7)

## 🙏 Acknowledgments

- Thanks to Twitch for providing the API
- Spring Boot community for the excellent framework

## 🆘 Support

For issues and feature requests:
1. Check existing [issues](https://github.com/yourusername/twitch-etl-analytics/issues)
2. Create a new issue with detailed description
3. Include steps to reproduce any bugs

## 🎯 Future Enhancements

- [ ] Add user authentication
- [ ] Implement data visualization charts
- [ ] Add email notifications for stream alerts
- [ ] Create mobile-responsive design
- [ ] Add multi-language support
- [ ] Implement caching for better performance
