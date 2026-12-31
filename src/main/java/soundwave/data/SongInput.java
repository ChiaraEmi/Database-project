package soundwave.data;

import java.util.List;
import java.util.Objects;

/**
 * Data structure used as input for inserting a song within an album transaction.
 */
public final class SongInput {

    private final String title;
    private final int duration;
    private final String description;
    private final int trackNumber;
    private final int artistCodeForSong;
    private final List<String> genres;
    private final List<Integer> collabArtistCodes;

    /**
     * Constructs a new SongInput instance.
     *
     * @param title the song title.
     * @param duration the duration in seconds.
     * @param description the description.
     * @param trackNumber the track number.
     * @param artistCodeForSong the artist code.
     * @param genres the list of genres.
     * @param collabArtistCodes the collaborators artist code.
     */
    public SongInput(
            /*ORDER TYPE PROBLEM QUERRY
            T-D-NT-DS-CA-LG*/
            final String title,
            final int duration,
            final int trackNumber,
            final String description,
            final int artistCodeForSong,
            final List<String> genres,
            final List<Integer> collabArtistCodes
    ) {
        this.title = title == null ? "" : title;
        this.duration = duration;
        this.trackNumber = trackNumber;
        this.description = description == null ? "" : description;
        this.artistCodeForSong = artistCodeForSong;
        this.genres = genres == null ? List.of() : List.copyOf(genres);
        this.collabArtistCodes = collabArtistCodes == null ? List.of() : List.copyOf(collabArtistCodes);
    }

    /**
     * Returns the song title.
     * 
     * @return the title.
     */
    public String getTitle() {
        return title;
    }

    /**
     * Returns the song duration.
     * 
     * @return the duration.
     */
    public int getDuration() {
        return duration;
    }

    /**
     * Returns the description.
     * 
     * @return the description.
     */
    public String getDescription() {
        return description;
    }

    /**
     * Returns the track number.
     * 
     * @return the track number.
     */
    public int getTrackNumber() {
        return trackNumber;
    }

    /**
     * Returns the artist code for the song.
     * 
     * @return the artist code.
     */
    public int getArtistCodeForSong() {
        return artistCodeForSong;
    }

    /**
     * Returns the list of genres.
     * 
     * @return the genres list.
     */
    public List<String> getGenres() {
        return List.copyOf(genres);
    }

    /**
     * Returns the list of the collaborators artist codes.
     * 
     * @return the list of artist codes for the collaborators.
     */
    public List<Integer> getCollabArtistCodes() { 
        return List.copyOf(collabArtistCodes); 
    }

    @Override
    public boolean equals(final Object other) {
        if (other == this) {
            return true;
        } else if (other == null) {
            return false;
        } else if (other instanceof SongInput s) {
            return s.duration == this.duration
                    && s.trackNumber == this.trackNumber
                    && s.artistCodeForSong == this.artistCodeForSong
                    && s.title.equals(this.title)
                    && s.description.equals(this.description)
                    && s.genres.equals(this.genres)
                    && s.collabArtistCodes.equals(this.collabArtistCodes);
        } else {
            return false;
        }
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.title, this.duration, this.trackNumber,
                            this.description, this.artistCodeForSong, this.genres, this.collabArtistCodes);
    }
}
