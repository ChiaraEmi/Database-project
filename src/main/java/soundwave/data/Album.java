package soundwave.data;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Represents an Album entity.
 */
public final class Album {
    private static final String ALBUM_TITLE = "TitoloAlbum";
    private static final String AVERAGE_RATING = "MediaVoti";
    private static final String ALBUM_TYPE = "TipoAlbum";

    private static final int EP_MIN_SONGS = 3;
    private static final int EP_MAX_SONGS = 6;
    private static final int LP_MIN_SONGS = 7;
    private static final int LP_MAX_SONGS = 12;

    private final int albumCode;
    private final int artistCode;
    private final String albumType;
    private final String title;
    private final String releaseDate;
    private final String recordCompany;
    private final double averageRating;
    private final int totalDuration;

    /**
     * Constructs a new Album instance.
     *
     * @param albumCode the album code.
     * @param artistCode the artist code associated with the album.
     * @param albumType the artist code associated with the album.
     * @param title the title of the album.
     * @param releaseDate the release year.
     * @param recordCompany the record company.
     * @param averageRating the average rating.
     * @param totalDuration the total duration in seconds.
     */
    public Album(final int albumCode, final int artistCode, final String albumType, final String title, final String releaseDate,
                 final String recordCompany, final double averageRating, final int totalDuration) {
        this.albumCode = albumCode;
        this.artistCode = artistCode;
        this.albumType = albumType;
        this.title = title == null ? "" : title;
        this.releaseDate = releaseDate;
        this.recordCompany = recordCompany == null ? "" : recordCompany;
        this.averageRating = averageRating;
        this.totalDuration = totalDuration;
    }

    /**
     * Gets the album code.
     *
     * @return the album code.
     */
    public int getAlbumCode() {
        return albumCode;
    }

    /**
     * Gets the artist code.
     *
     * @return the artist code.
     */
    public int getArtistCode() {
        return artistCode;
    }

    /**
     * Gets the album type.
     * 
     * @return the album type.
     */
    public String getAlbumType() {
        return this.albumType;
    }

    /**
     * Gets the title.
     *
     * @return the title.
     */
    public String getTitle() {
        return title;
    }

    /**
     * Gets the release year.
     *
     * @return the release year.
     */
    public String getReleaseDate() {
        return releaseDate;
    }

    /**
     * Gets the record company.
     *
     * @return the record company.
     */
    public String getRecordCompany() {
        return recordCompany;
    }

    /**
     * Gets the average rating.
     *
     * @return the average rating.
     */
    public double getAverageRating() {
        return averageRating;
    }

    /**
     * Gets the total duration.
     *
     * @return the total duration.
     */
    public int getTotalDuration() {
        return totalDuration;
    }

    @Override
    public boolean equals(final Object other) {
        if (other == this) {
            return true;
        } else if (other == null) {
            return false;
        } else if (other instanceof Album) {
            final var a = (Album) other;
            return a.albumCode == this.albumCode
                    && a.artistCode == this.artistCode
                    && a.title.equals(this.title)
                    && a.releaseDate.equals(this.releaseDate)
                    && a.recordCompany.equals(this.recordCompany)
                    && Double.compare(a.averageRating, this.averageRating) == 0
                    && a.totalDuration == this.totalDuration;
        } else {
            return false;
        }
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.albumCode, this.artistCode, this.title, this.releaseDate,
                            this.recordCompany, this.averageRating, this.totalDuration);
    }

    @Override
    public String toString() {
        return Printer.stringify(
            "Album",
            List.of(
                Printer.field("albumCode", this.albumCode),
                Printer.field("artistCode", this.artistCode),
                Printer.field("title", this.title),
                Printer.field("releaseYear", this.releaseDate),
                Printer.field("recordCompany", this.recordCompany),
                Printer.field("averageRating", this.averageRating),
                Printer.field("totalDuration", this.totalDuration)
            )
        );
    }

    /**
     * Returns the minimum and maximum number of songs allowed for the given album type.
     *
     * @param albumType the album type ("Singolo", "EP" or "LP").
     * 
     * @return an array of two integers {@code {min, max}}.
     */
    public static int[] limitsFor(final String albumType) {
        return switch (albumType == null ? "" : albumType) {
            case "Singolo" -> new int[]{1, 1};
            case "EP" -> new int[]{EP_MIN_SONGS, EP_MAX_SONGS};
            case "LP" -> new int[]{LP_MIN_SONGS, LP_MAX_SONGS};
            default -> new int[]{1, 1};
        };
    }

    /**
     * Data Access Object for Album operations.
     */
    public static final class DAO {

        private DAO() { }

        /**
         * Inserts a new album and its associated songs into the database within a transaction (OP 8).
         *
         * @param connection the database connection.
         * @param artistCode the artist code.
         * @param albumType the album type ("Singolo", "EP" or "LP").
         * @param title the album title.
         * @param releaseDate the release year.
         * @param recordCompany the record company.
         * @param songs the list of songs to insert.
         * 
         * @return the generated album code.
         */
        public static int insertAlbumWithSongs(final Connection connection, final int artistCode, 
                                               final String albumType, final String title, final String releaseDate, 
                                               final String recordCompany, final List<SongInput> songs) {
            boolean autoCommit = true;
            try {
                autoCommit = connection.getAutoCommit();
                connection.setAutoCommit(false);

                // Verifica esistenza dell'artista
                try (var checkStmt = DAOUtils.prepare(connection, Queries.CHECK_ARTIST_EXISTS, artistCode);
                     var resultSet = checkStmt.executeQuery()) {
                    if (!resultSet.next()) {
                        throw new DAOException("Artist with ID " + artistCode + " does not exist.");
                    }
                }

                // Calcolo in memoria della durata totale dell'album
                final int totalDuration = songs == null
                ? 0
                : songs.stream().mapToInt(SongInput::getDuration).sum();

                // Inserimento dell'Album
                int albumCode = -1;
                try (var statement = DAOUtils.prepareWithKeys(
                    connection,
                    Queries.INSERT_ALBUM,
                    java.sql.Statement.RETURN_GENERATED_KEYS,
                    artistCode, albumType, title, releaseDate, recordCompany, totalDuration
                )) {
                    statement.executeUpdate();

                    try (var resultSet = statement.getGeneratedKeys()) {
                        if (resultSet.next()) {
                            albumCode = resultSet.getInt(1);
                        } else {
                            throw new DAOException("Unable to retrieve generated key for Album.");
                        }
                    }
                }

                // Inserimento dei brani correlati tramite Song.DAO.insert
                for (final var songInput : songs) {
                    Song.DAO.insert(
                        connection,
                        albumCode,
                        songInput.getTitle(),
                        songInput.getDuration(),
                        songInput.getDescription(),
                        songInput.getTrackNumber(),
                        songInput.getArtistCodeForSong(),
                        songInput.getCollabArtistCodes(),
                        songInput.getGenres(),
                        releaseDate,
                        false
                    );
                }

                connection.commit();
                return albumCode;

            } catch (final Exception e) {

                try {
                    connection.rollback();
                } catch (final SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                throw new DAOException(e);

            } finally {

                try {
                    connection.setAutoCommit(autoCommit);
                } catch (final SQLException ignored) {
                    // Intentionally ignored
                }
            }
        }

        /**
         * Updates the average rating of an album based on its current reviews.
         *
         * @param connection the database connection.
         * @param albumCode  the album code.
         * 
         * @throws DAOException if a database access error occurs while updating the rating.
         */
        public static void updateAverageRating(final Connection connection, final int albumCode) {
            try (var stmt = DAOUtils.prepare(connection, Queries.UPDATE_ALBUM_AVERAGE_RATING, albumCode, albumCode)) {
                stmt.executeUpdate();
            } catch (final SQLException e) {
                throw new DAOException(e);
            }
        }

        /**
         * Retrieves album details, artist name, and tracklist using Queries.ALBUM_INFO.
         *
         * @param connection the database connection.
         * @param albumCode the album code.
         * 
         * @return an AlbumWithSongs object containing all album and track data.
         */
        public static AlbumWithSongs getAlbumInfo(final Connection connection, final int albumCode) {
            Album album = null;
            String artistName = "";
            final List<AlbumSong> songs = new ArrayList<>();

            try (var statement = DAOUtils.prepare(connection, Queries.ALBUM_INFO, albumCode);
                 var resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    if (album == null) {
                        album = new Album(
                            resultSet.getInt("CodiceAlbum"),
                            resultSet.getInt("CodiceArtista"),
                            resultSet.getString(ALBUM_TYPE),
                            resultSet.getString(ALBUM_TITLE),
                            resultSet.getString("DataPubblicazione"),
                            resultSet.getString("CasaDiscografica"),
                            resultSet.getDouble(AVERAGE_RATING),
                            resultSet.getInt("DurataTotale")
                        );
                        artistName = resultSet.getString("NomeDArte");
                    }
                    songs.add(new AlbumSong(
                        resultSet.getInt("NumeroTraccia"),
                        resultSet.getString("TitoloBrano"),
                        resultSet.getInt("DurataBranoSecondi")
                    ));
                }

                if (album == null) {
                    throw new DAOException("Album with code " + albumCode + " not found.");
                }

            } catch (final SQLException e) {
                throw new DAOException(e);
            }

            return new AlbumWithSongs(album, artistName, songs);
        }

        /**
         * Retrieves a list of albums matching a partial name using Queries.SELECT_ALBUMS_BY_NAME.
         *
         * @param connection the database connection.
         * @param query the partial album title search query.
         * 
         * @return a list of matching Album objects.
         */
        public static List<Album> getByPartialTitle(final Connection connection, final String query) {
            final List<Album> albums = new ArrayList<>();
            final String searchPattern = "%" + (query != null ? query : "") + "%";

            try (var statement = DAOUtils.prepare(connection, Queries.SELECT_ALBUMS_BY_NAME, searchPattern);
                 var resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    albums.add(new Album(
                        resultSet.getInt("CodiceAlbum"),
                        resultSet.getInt("CodiceArtista"),
                        resultSet.getString(ALBUM_TYPE),
                        resultSet.getString(ALBUM_TITLE),
                        resultSet.getString("DataPubblicazione"),
                        resultSet.getString("CasaDiscografica"),
                        resultSet.getDouble(AVERAGE_RATING),
                        resultSet.getInt("DurataTotale")
                    ));
                }
            } catch (final SQLException e) {
                throw new DAOException(e);
            }
            return albums;
        }

        /**
         * Alias for getAlbumInfo to match DBModel call.
         *
         * @param connection the database connection.
         * @param albumCode the album code.
         * 
         * @return an AlbumWithSongs object containing album info and tracklist.
         */
        public static AlbumWithSongs getAlbumWithSongs(final Connection connection, final int albumCode) {
            return getAlbumInfo(connection, albumCode);
        }

        /**
         * Retrieves reviews for an album formatted as strings for DBModel.
         *
         * @param connection the database connection.
         * @param albumCode the album code.
         * 
         * @return a list of formatted review strings.
         */
        public static List<String> getAlbumReviews(final Connection connection, final int albumCode) {
            final List<String> reviewStrings = new ArrayList<>();
            for (final Review review : Review.DAO.getReviewsForAlbum(connection, albumCode)) {
                reviewStrings.add("Utente: " + review.getUsername() + " - Voto: " + review.getRating() 
                                    + " - Commento: " + review.getComment());
            }
            return reviewStrings;
        }

        /**
         * Retrieves the global average rating across all albums.
         *
         * @param connection the database connection.
         * 
         * @return the global average rating as a double, or 0.0 if no ratings are found.
         * @throws DAOException if a database access error occurs.
         */
        public static double getGlobalAverageRating(final Connection connection) {
            try (var statement = DAOUtils.prepare(connection, Queries.SELECT_GLOBAL_AVERAGE_RATING);
                var resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getDouble(1);
                }
            } catch (final SQLException e) {
                throw new DAOException(e);
            }
            return 0.0;
        }

        /**
         * Retrieves albums with a review average higher than the global average.
         *
         * @param connection the database connection.
         * 
         * @return a list of strings representing the top albums.
         */
        public static List<String> getAlbumsAboveGlobalAverage(final Connection connection) {
            final List<String> albums = new ArrayList<>();
            try (var statement = DAOUtils.prepare(connection, Queries.SELECT_ALBUMS_ABOVE_GLOBAL_AVG_RATING);
                 var resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    albums.add("Album: " + resultSet.getString(ALBUM_TITLE) 
                                + " - Media Voti: " + resultSet.getDouble(AVERAGE_RATING));
                }
            } catch (final SQLException e) {
                throw new DAOException(e);
            }
            return albums;
        }

        /**
         * Retrieves partial information about an artist's albums.
         * 
         * @param connection the database connection.
         * @param artistCode the artist code.
         * 
         * @return a list of string representing an artist's albums.
         */
        public static List<String> getAlbumsByArtist(final Connection connection, final int artistCode) {
            final List<String> albums = new ArrayList<>();
            try (var statement = DAOUtils.prepare(connection, Queries.ALBUM_SMALL, artistCode);
                 var resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                    albums.add("Album: " + resultSet.getString(ALBUM_TITLE) 
                                + " - TipoAlbum: " + resultSet.getString(ALBUM_TYPE));
                    }
            } catch (final SQLException e) {
                throw new DAOException(e);
            }
            return albums;
        }

        /**
         * Container class for complete album info, artist name, and its tracklist.
         */
        public static final class AlbumWithSongs {
            private final Album album;
            private final String artistName;
            private final List<AlbumSong> songs;

            /**
             * Constructs a new AlbumWithSongs container.
             * 
             * @param album      the album information.
             * @param artistName the name of the artist.
             * @param songs      the list of songs belonging to the album.
             */
            public AlbumWithSongs(final Album album, final String artistName, final List<AlbumSong> songs) {
                this.album = album;
                this.artistName = artistName;
                this.songs = songs != null ? new ArrayList<>(songs) : new ArrayList<>();
            }

            /**
             * Returns the album information.
             * 
             * @return the album object.
             */
            public Album getAlbum() {
                return album;
            }

            /**
             * Returns the name of the artist.
             * 
             * @return the artist name.
             */
            public String getArtistName() {
                return artistName;
            }

            /**
             * Returns the tracklist of the album.
             * 
             * @return the list of album songs.
             */
            public List<AlbumSong> getSongs() {
                return List.copyOf(this.songs);
            }
        }

        /**
         * Represents a song entry in the album tracklist.
         */
        public static final class AlbumSong {
            private final int trackNumber;
            private final String title;
            private final int durationSeconds;

            /**
             * Constructs a new AlbumSong entry.
             * 
             * @param trackNumber     the track number on the album.
             * @param title           the title of the song.
             * @param durationSeconds the duration of the song in seconds.
             */
            public AlbumSong(final int trackNumber, final String title, final int durationSeconds) {
                this.trackNumber = trackNumber;
                this.title = title;
                this.durationSeconds = durationSeconds;
            }

            /**
             * Returns the track number of the song.
             * 
             * @return the track number.
             */
            public int getTrackNumber() {
                return trackNumber;
            }

            /**
             * Returns the title of the song.
             * 
             * @return the song title.
             */
            public String getTitle() {
                return title;
            }

            /**
             * Returns the duration of the song in seconds.
             * 
             * @return the duration in seconds.
             */
            public int getDurationSeconds() {
                return durationSeconds;
            }
        }
    }
}
