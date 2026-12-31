package soundwave.data;

/**
 * Contains SQL query constants used by DAO classes.
 */
public final class Queries {

    // --- OP 1: REGISTRAZIONE NUOVO UTENTE ---
    public static final String CHECK_USERNAME_EXISTS = 
        """
        SELECT Username
        FROM Utenti
        WHERE Username = ?
        """;

    public static final String CHECK_EMAIL_EXISTS = 
        """
        SELECT Username
        FROM Utenti
        WHERE Email = ?
        """;

    public static final String INSERT_USER = 
        """
        INSERT INTO Utenti (Username, Email, Password, Nome, Cognome, DataNascita, Paese, CreditoBonus)
        VALUES (?, ?, ?, ?, ?, ?, ?, 0)
        """;

    public static final String INSERT_INVITECODE = 
        """
        INSERT INTO CodiciInvito (Codice, Username)
        VALUES (?, ?)
        """;

    // --- OP 2: ATTIVAZIONE DI UNA SOTTOSCRIZIONE ---

    public static final String SELECT_ALL_PLANS =
    """
    SELECT CodiceAbbonamento, TipoAbbonamento, Durata, Costo
    FROM Abbonamenti
    ORDER BY Durata, Costo
    """;

    // --- 2.1: STANDARD ---
    public static final String CHECK_ACTIVE_SUBSCRIPTION = 
        """
        SELECT CodiceSottoscrizione
        FROM Sottoscrizioni
        WHERE Username= ? AND Stato = 'Attiva'
        """;

    public static final String INSERT_SUBSCRIPTION_STANDARD = 
        """
        INSERT INTO Sottoscrizioni (Username, CodiceAbbonamento, CodicePromozione, CodiceInvito, 
        DataInizio, DataFine, Stato, RinnovoAutomatico) 
        SELECT ?, A.CodiceAbbonamento, NULL, NULL, CURRENT_DATE, CURRENT_DATE + INTERVAL A.Durata MONTH, 
                'Attiva', ?
        FROM Abbonamenti A
        WHERE A.CodiceAbbonamento= ?;
        """;

    public static final String INSERT_TRANSACTION_STANDARD = 
        """
        INSERT INTO Transazioni (CodiceSottoscrizione, Importo, MetodoPagamento, Stato)
        SELECT ?, A.Costo, ?, 'Completata'
        FROM Abbonamenti A
        WHERE A.CodiceAbbonamento= ?;
        """;

    // --- 2.2: CON CODICE PROMOZIONALE ---
    public static final String CHECK_PROMOTION_VALIDITY = 
        """
        SELECT P.CodicePromozione, P.TipoSconto, P.ValoreSconto, P.MesiRichiesti, A.Costo, A.Durata
        FROM Promozioni P
        JOIN ValiditaPromozioni V ON V.CodicePromozione = P.CodicePromozione
        JOIN Abbonamenti A ON A.CodiceAbbonamento = V.CodiceAbbonamento
        WHERE P.CodicePromozione=? 
        AND A.CodiceAbbonamento=? 
        AND CURRENT_DATE BETWEEN P.DataInizioPromo AND P.DataFinePromo
        AND (P.MesiRichiesti IS NULL OR A.Durata >= P.MesiRichiesti)
        """;

    public static final String INSERT_SUBSCRIPTION_PROMOTIONAL = 
        """
        INSERT INTO Sottoscrizioni (Username, CodiceAbbonamento, CodicePromozione, CodiceInvito, 
        DataInizio, DataFine, Stato, RinnovoAutomatico) 
        SELECT ?, A.CodiceAbbonamento, P.CodicePromozione, NULL, CURRENT_DATE, 
                CURRENT_DATE + INTERVAL A.Durata MONTH, 'Attiva', ?
        FROM Abbonamenti A
        JOIN ValiditaPromozioni V ON  V.CodiceAbbonamento = A.CodiceAbbonamento 
        JOIN Promozioni P ON P.CodicePromozione = V.CodicePromozione
        WHERE P.CodicePromozione = ? 
        AND A.CodiceAbbonamento = ? 
        AND CURRENT_DATE BETWEEN P.DataInizioPromo AND P.DataFinePromo
        """;

    public static final String INSERT_TRANSACTION_PROMOTIONAL = 
        """
        INSERT INTO Transazioni (CodiceSottoscrizione, Importo, MetodoPagamento, Stato)
        VALUES (?, ?, ?, 'Completata')
        """;

    // --- 2.3: CON CODICE INVITO ---
    public static final String CHECK_IS_FIRST_SUBSCRIPTION = 
        """
        SELECT CodiceSottoscrizione
        FROM Sottoscrizioni
        WHERE Username= ?
        """;

    public static final String CHECK_INVITECODE = 
        """
        SELECT Codice, DataGenerazione, Username
        FROM CodiciInvito
        WHERE Codice = ?
        """;

    public static final String SELECT_PLAN_PRICE = 
        """
        SELECT Costo
        FROM Abbonamenti
        WHERE CodiceAbbonamento = ?
        """;

    public static final String INSERT_SUBSCRIPTION_INVITE = 
        """
        INSERT INTO Sottoscrizioni (Username, CodiceAbbonamento, CodicePromozione, CodiceInvito, DataInizio, 
        DataFine, Stato, RinnovoAutomatico) 
        SELECT ?, A.CodiceAbbonamento, NULL, CI.Codice, CURRENT_DATE, 
                CURRENT_DATE + INTERVAL A.Durata MONTH, 'Attiva', ?
        FROM CodiciInvito CI JOIN Abbonamenti A 
        WHERE CI.Codice=? 
        AND A.CodiceAbbonamento=?;
        """;

    public static final String INSERT_TRANSACTION_INVITE = 
        """
        INSERT INTO Transazioni ( CodiceSottoscrizione, Importo, MetodoPagamento, Stato)
        VALUES (?, ?, ?, 'Completata')
        """;

    public static final String UPDATE_BONUS_CREDIT = 
        """
        UPDATE Utenti
        SET CreditoBonus = CreditoBonus + 2
        WHERE Username = ?;
        """;

    // --- OP 3: RINNOVO AUTOMATICO E ANNULAMENTO DELLA SOTTOSCRIZIONE ---

    // ---  3.1: RINNOVO AUTOMATICO ---

    public static final String LAST_PAYMENT_METHOD = 
        """
        SELECT MetodoPagamento
        FROM Transazioni
        WHERE CodiceSottoscrizione = ?
        ORDER BY Data DESC
        LIMIT 1
        """;

    public static final String FIND_AUTO_RENEWALS = 
        """
        SELECT S.CodiceSottoscrizione, S.CodiceAbbonamento, S.Username, A.Durata
        FROM Sottoscrizioni S
        JOIN Abbonamenti A ON A.CodiceAbbonamento = S.CodiceAbbonamento
        WHERE S.Stato = 'Attiva' 
        AND S.RinnovoAutomatico = TRUE
        AND S.DataFine = CURRENT_DATE
        """;

    public static final String RENEW_SUBSCRIPTION = 
        """
        UPDATE Sottoscrizioni S
        SET DataFine = DataFine + INTERVAL ( SELECT Durata
                                            FROM Abbonamenti A
                                            WHERE A.CodiceAbbonamento = S.CodiceAbbonamento
        ) MONTH
        WHERE CodiceSottoscrizione = ?;
        """;

    public static final String INSERT_RENEWAL_TRANSACTION = 
        """
        INSERT INTO Transazioni (CodiceSottoscrizione, Importo, MetodoPagamento, Stato)
        SELECT S.CodiceSottoscrizione, A.Costo, ?, ?
        FROM Sottoscrizioni S 
        JOIN Abbonamenti A ON  A.CodiceAbbonamento = S.CodiceAbbonamento
        WHERE S.CodiceSottoscrizione = ?
        """;

    public static final String CANCEL_RENEWAL = 
        """
        UPDATE Sottoscrizioni
        SET RinnovoAutomatico = FALSE
        WHERE CodiceSottoscrizione = ? AND Stato = 'Attiva'
        """;

    public static final String EXPIRE_SUBSCRIPTION = 
        """
        UPDATE Sottoscrizioni
        SET Stato = 'Scaduta'
        WHERE CodiceSottoscrizione = ? AND DataFine < CURRENT_DATE
        """;

    // --- OP 4: RISCATTO CON CREDITI BONUS ---
    public static final String SELECT_BONUS_CREDIT = 
        """
        SELECT CreditoBonus
        FROM Utenti
        WHERE Username= ?
        """;

    public static final String CHECK_BONUS_CREDIT = 
        """
        SELECT Username, CreditoBonus
        FROM Utenti
        WHERE Username= ? AND CreditoBonus >= 2
        """;

    public static final String EXPIRE_EXPIRED_SUBSCRIPTIONS = 
        """
        UPDATE Sottoscrizioni
        SET Stato = 'Scaduta', RinnovoAutomatico = FALSE
        WHERE Stato = 'Attiva' AND DataFine < CURRENT_DATE
        """;

    public static final String ENABLE_RENEWAL = 
        """
        UPDATE Sottoscrizioni
        SET RinnovoAutomatico = TRUE
        WHERE CodiceSottoscrizione = ? AND Stato = 'Attiva'
        """;

    public static final String CHECK_MONTHLY_SUBSCRIPTION = 
        """
        SELECT 1
        FROM Abbonamenti
        WHERE CodiceAbbonamento= ? AND Durata = 1
        """;

    public static final String DEBIT_BONUS_CREDIT =
        """
        UPDATE Utenti
        SET CreditoBonus = CreditoBonus - 2
        WHERE Username = ? AND CreditoBonus >= 2;
        """;

    public static final String CHECK_AUTO_RENEW_STATUS = 
        """
        SELECT RinnovoAutomatico
        FROM Sottoscrizioni
        WHERE CodiceSottoscrizione = ? AND Stato = 'Attiva'
        """;

    public static final String INSERT_SUBSCRIPTION_BONUS_CREDIT = 
        """
        INSERT INTO Sottoscrizioni (Username, CodiceAbbonamento, CodicePromozione, CodiceInvito, 
                                    DataInizio, DataFine, Stato, RinnovoAutomatico) 
        VALUES (?, ?, NULL, NULL, CURRENT_DATE, CURRENT_DATE + INTERVAL 1 MONTH, 'Attiva', ?);
        """;

    public static final String INSERT_TRANSACTION_BONUS_CREDIT = 
        """
        INSERT INTO Transazioni ( CodiceSottoscrizione, Importo, MetodoPagamento, Stato)
        VALUES ( ?,0, 'Crediti Bonus', 'Completata')
        """;

    public static final String CHECK_ACTIVE_MONTHLY_SUBSCRIPTION =
        """
        SELECT S.CodiceSottoscrizione, S.DataFine, A.Durata
        FROM Sottoscrizioni S 
        JOIN Abbonamenti A ON A.CodiceAbbonamento = S.CodiceAbbonamento
        WHERE S.CodiceSottoscrizione = ? AND S.Username=? AND S.Stato= 'Attiva' AND A.Durata = 1
        """;

    public static final String EXTEND_SUBSCRIPTION_BONUS_CREDIT = 
        """
        UPDATE Sottoscrizioni
        SET DataFine = DataFine + INTERVAL 1 MONTH
        WHERE CodiceSottoscrizione = ? AND Username=? AND Stato= 'Attiva'
        """;

    // --- OP 5: VISUALIZZAZIONE SOTTOSCRIZIONI E TRANSAZIONI ---
    public static final String SELECT_SUBSCRIPTIONS_WITH_TRANSACTIONS =
        """
        SELECT S.CodiceSottoscrizione, A.TipoAbbonamento AS TipoAbbonamento, S.DataInizio, S.DataFine, 
                S.Stato AS StatoSottoscrizione, S.CodicePromozione, S.CodiceInvito, S.RinnovoAutomatico, 
                T.CodiceTransazione, T.Data AS DataTransazione, T.Importo, T.MetodoPagamento, 
                T.Stato AS StatoTransazione
        FROM Sottoscrizioni S
        JOIN Abbonamenti A ON  A.CodiceAbbonamento = S.CodiceAbbonamento 
        LEFT JOIN Transazioni T ON S.CodiceSottoscrizione = T.CodiceSottoscrizione
        WHERE S.Username=? 
        ORDER BY T.Data DESC;
        """;

    // --- OP 6: INSERIMENTO CAMPAGNA PROMOZIONALE ---
    public static final String INSERT_PROMOTIONAL_CAMPAIGN = 
        """
        INSERT INTO Promozioni (CodicePromozione, Nome, Descrizione, DataInizioPromo, DataFinePromo, 
        TipoSconto, ValoreSconto, MesiRichiesti)
        VALUES ( ?, ?, ?, ?, ?, ?, ?, ?)
        """;

    public static final String INSERT_PROMOTIONAL_VALIDITY = 
        """
        INSERT INTO ValiditaPromozioni (CodicePromozione, CodiceAbbonamento)
        VALUES (?, ?)
        """;

    // --- OP 7: INSERIMENTO ARTISTA ---
    public static final String INSERT_ARTIST = 
        """
        INSERT INTO Artisti (NomeDArte, Nome, Cognome, DataNascita, PaeseProvenienza, Biografia, 
        AnnoInizioAttivita, TipoArtista)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?)
        """;

    public static final String SELECT_ALBUM_ARTISTS = 
        """
        SELECT CodiceArtista, NomeDArte 
        FROM Artisti 
        WHERE TipoArtista != 'Autore Podcast'
        ORDER BY NomeDArte ASC
        """;

    public static final String SELECT_PODCAST_AUTHORS = 
        """
        SELECT CodiceArtista, NomeDArte 
        FROM Artisti 
        WHERE TipoArtista = 'Autore Podcast'
        ORDER BY NomeDArte ASC
        """;

    public static final String CHECK_IS_PODCAST_AUTHOR = 
        """
        SELECT CodiceArtista 
        FROM Artisti 
        WHERE CodiceArtista = ? AND TipoArtista = 'Autore Podcast'
        """;

    public static final String CHECK_ARTIST_EXISTS = 
        """
        SELECT CodiceArtista, NomeDArte 
        FROM Artisti 
        WHERE CodiceArtista = ?
        """;

    // --- OP 8: INSERIMENTO ALBUM E BRANI ---

    public static final String INSERT_ALBUM = 
        """
        INSERT INTO Album (CodiceArtista, TipoAlbum, TitoloAlbum, DataPubblicazione, CasaDiscografica, DurataTotale)
        VALUES (?, ?, ?, ?, ?, ?)
        """;

    public static final String INSERT_CONTENUTO_BRANO = 
        """
        INSERT INTO Contenuti (Titolo, Durata, Descrizione, DataPubblicazione, TipoContenuto)
        VALUES (?, ?, ?, ?, 'Brano')
        """;

    public static final String INSERT_BRANO = 
        """
        INSERT INTO Brani (CodiceBrano, CodiceAlbum, NumeroTraccia)
        VALUES (?, ?, ?)
        """;

    /*Solo manutenzione/ripristino: ricalcola DurataTotale a partire da Brani/Contenuti.
    NON utilizzato da OP 8 (calcolato in memoria) né da OP 18 (legge Album)*/    
    public static final String UPDATE_ALBUM_DURATION = 
        """
        UPDATE Album 
        SET DurataTotale = (
            SELECT SUM(C.Durata) 
            FROM Brani B 
            JOIN Contenuti C ON B.CodiceBrano = C.CodiceContenuto 
            WHERE B.CodiceAlbum = ?
        )
        WHERE CodiceAlbum = ?
        """;

    public static final String UPDATE_ALBUM_AVERAGE_RATING =
        """
        UPDATE Album
        SET MediaVoti = COALESCE(
            (SELECT AVG(Voto) FROM Recensioni WHERE CodiceAlbum = ?),
            0
        )
        WHERE CodiceAlbum = ?
        """;

    public static final String INSERT_CANTARE = 
        """
        INSERT INTO Cantare (CodiceArtista, CodiceBrano)
        VALUES (?, ?)
        """;

    public static final String INSERT_APPARTENENZA = 
        """
        INSERT INTO Appartenenze (CodiceBrano, NomeGenere)
        VALUES (?, ?)
        """;

    public static final String INSERT_GENRE_IF_NOT_EXISTS = 
        """
        INSERT IGNORE INTO Generi (NomeGenere)
        VALUES (?)
        """;

    // --- OP 9: INSERIMENTO PODCAST ---
    public static final String INSERT_PODCAST = 
        """
        INSERT INTO Podcast (CodiceArtista, NomePodcast, DescrizionePodcast, Categoria)
        VALUES (?, ?, ?, ?)
        """;

    public static final String SELECT_ALL_PODCASTS = 
        """
        SELECT CodicePodcast, CodiceArtista, NomePodcast, DescrizionePodcast, Categoria 
        FROM Podcast 
        ORDER BY NomePodcast ASC
        """;

    public static final String CHECK_PODCAST_EXISTS = 
        """
        SELECT CodicePodcast, NomePodcast FROM Podcast 
        WHERE CodicePodcast = ?
        """;

    // --- OP 10: INSERIMENTO EPISODIO ---
    public static final String INSERT_CONTENUTO = 
        """
        INSERT INTO Contenuti (Titolo, Durata, Descrizione, DataPubblicazione, TipoContenuto)
        VALUES (?, ?, ?, ?, ?)
        """;

    public static final String INSERT_EPISODIO = 
        """
        INSERT INTO Episodi (CodiceEpisodio, CodicePodcast, NumeroEpisodio)
        VALUES (?, ?, ?)
        """;

    // --- OP 11: GENERAZIONE EVENTO DI ASCOLTO ---
    public static final String CHECK_UTENTE_EXISTS = 
        """
        SELECT Username 
        FROM Utenti 
        WHERE Username = ?
        """;

    public static final String CHECK_CONTENUTO_EXISTS = 
        """
        SELECT CodiceContenuto 
        FROM Contenuti 
        WHERE CodiceContenuto = ?
        """;

    public static final String INSERT_EVENTO_ASCOLTO = 
        """
        INSERT INTO EventiAscolto (Username, CodiceContenuto, DataOra, Dispositivo, DurataEvento)
        VALUES (?, ?, CURRENT_TIMESTAMP, ?, ?)
        """;

    // --- OP 12: CREAZIONE PLAYLIST ---
    public static final String INSERT_PLAYLIST = 
        """
        INSERT INTO Playlist (Username, NomePlaylist, DataCreazione, Visibilità, Collaborativa)
        VALUES (?, ?, CURRENT_DATE, ?, ?)
        """;

    public static final String SELECT_PLAYLISTS_BY_USER = 
        """
        SELECT DISTINCT p.CodicePlaylist, p.Username, p.NomePlaylist, p.DataCreazione, p.Visibilita, p.Collaborativa 
        FROM Playlist p
        LEFT JOIN Collaborazioni c ON p.CodicePlaylist = c.CodicePlaylist
        WHERE p.Username = ? OR (p.Collaborativa = TRUE AND c.Username = ?)
        ORDER BY p.NomePlaylist ASC
        """;

    // --- RICERCA CONTENUTI PER TITOLO ---
    public static final String SELECT_CONTENTS_BY_NAME = 
        """
        SELECT CodiceContenuto, Titolo, Durata, Descrizione, DataPubblicazione, TipoContenuto
        FROM Contenuti 
        WHERE Titolo LIKE ? 
        ORDER BY Titolo ASC
        """;

    // --- OP 13: AGGIUNTA / RIMOZIONE BRANO DA PLAYLIST ---
    public static final String CHECK_PERMESSI_PLAYLIST = 
        """
        SELECT P.CodicePlaylist 
        FROM Playlist P
        LEFT JOIN Collaborazioni C ON P.CodicePlaylist = C.CodicePlaylist
        WHERE P.CodicePlaylist = ? 
        AND (P.Username = ? OR C.Username = ?)
        """;

    public static final String CHECK_DUPLICATE_TRACK_IN_PLAYLIST = 
        """
        SELECT 1 
        FROM Inclusioni 
        WHERE CodicePlaylist = ? AND CodiceBrano = ?
        """;

    public static final String ADD_BRANO_TO_PLAYLIST = 
        """
        INSERT INTO Inclusioni (CodicePlaylist, CodiceBrano)
        VALUES (?, ?)
        """;

    public static final String REMOVE_BRANO_FROM_PLAYLIST = 
        """
        DELETE FROM Inclusioni
        WHERE CodicePlaylist = ? 
        AND CodiceBrano = ?
        """;

    // --- LIKE / BRANI PREFERITI ---
    public static final String INSERT_LIKE = 
       """
       INSERT INTO LikeBrani(Username, CodiceBrano)
       VALUES (?,?)
       """;

    public static final String DELETE_LIKE =
        """
        DELETE FROM LikeBrani
        WHERE Username= ?
        AND CodiceBrano= ?
        """;

    public static final String SELECT_LIKED_SONGS = 
        """
        SELECT 
            b.CodiceBrano,
            c.Titolo
        FROM Brani b
        JOIN LikeBrani l ON b.CodiceBrano = l.CodiceBrano 
        JOIN Contenuti c ON b.CodiceBrano = c.CodiceContenuto 
        WHERE l.Username = ?
        """;

    public static final String SELECT_LIKED_TRACKS_BY_USER = 
        """
        SELECT 
            b.CodiceBrano, 
            c.Titolo 
        FROM LikeBrani lb 
        JOIN Brani b ON lb.CodiceBrano = b.CodiceBrano 
        JOIN Contenuti c ON b.CodiceBrano = c.CodiceContenuto 
        WHERE lb.Username = ? 
        ORDER BY c.Titolo ASC
        """;

    public static final String INSERT_LIKE_BRANO = 
        """
        INSERT INTO LikeBrani (Username, CodiceBrano)
        VALUES (?, ?)
        """;

    public static final String REMOVE_LIKE_BRANO = 
        """
        DELETE FROM LikeBrani
        WHERE Username = ? AND CodiceBrano = ?
        """;

    // --- FOLLOW ARTISTI ---
    public static final String INSERT_FOLLOW =
        """
        INSERT INTO Follow(Username, CodiceArtista, DataInizio, DataFine)
        VALUES (?,?,?,NULL)
        ON DUPLICATE KEY UPDATE
            DataInizio = IF(DataFine IS NULL, DataInizio, VALUES(DataInizio)),
            DataFine = NULL
        """;

    public static final String UPDATE_UNFOLLOW =
        """
        UPDATE Follow
        SET DataFine = CURRENT_DATE
        WHERE Username= ?
        AND CodiceArtista= ?
        AND DataFine IS NULL
        """;

    public static final String SELECT_FOLLOWED_ARTISTS_BY_USER = 
        """
        SELECT a.CodiceArtista, a.NomeDArte
        FROM Follow f
        JOIN Artisti a ON f.CodiceArtista = a.CodiceArtista
        WHERE f.Username = ? AND f.DataFine IS NULL
        ORDER BY a.NomeDArte ASC
        """;

    // --- RECENSIONI ALBUM ---
    public static final String UPSERT_REVIEW = 
        """
        INSERT INTO Recensioni(Username, CodiceAlbum, Voto, Commento, DataRecensione)
        VALUES(?,?,?,?,?)
        ON DUPLICATE KEY UPDATE 
        Voto = VALUES(Voto),
        Commento = VALUES(Commento),
        DataRecensione = VALUES(DataRecensione)
        """;

    public static final String SELECT_REVIEWS_FOR_ALBUM = 
        """
        SELECT *
        FROM Recensioni
        WHERE CodiceAlbum = ?
        """;

    // --- RICERCA ALBUM E ARTISTI ---
    public static final String SELECT_ALBUMS_BY_NAME = 
        """
        SELECT A.*
        FROM Album A
        JOIN Artisti Art ON A.CodiceArtista = Art.CodiceArtista
        WHERE A.TitoloAlbum LIKE ?
        ORDER BY A.TitoloAlbum ASC
        """;

    public static final String ALBUM_INFO =
        """
         SELECT
            C.Titolo AS TitoloBrano,
            C.Durata AS DurataBranoSecondi,
            B.NumeroTraccia,
            Art.NomeDArte,
            A.*
        FROM Album A
        JOIN Artisti Art ON A.CodiceArtista = Art.CodiceArtista
        JOIN Brani B ON A.CodiceAlbum = B.CodiceAlbum
        JOIN Contenuti C ON B.CodiceBrano = C.CodiceContenuto
        WHERE A.CodiceAlbum= ?
        ORDER BY B.NumeroTraccia ASC
        """;

    public static final String ALBUM_SMALL =
    """
       SELECT TitoloAlbum, TipoAlbum
       FROM Album
       WHERE CodiceArtista = ?
    """;
    public static final String SELECT_ARTISTS_BY_PARTIAL_NAME =
        """
        SELECT CodiceArtista, NomeDArte 
        FROM Artisti 
        WHERE NomeDArte LIKE ? 
        ORDER BY NomeDArte ASC
        """;

    public static final String GET_ARTIST_FOLLOWERS =
        """
        SELECT
            (
                SELECT COUNT(*)
                FROM Follow F
                WHERE F.CodiceArtista = Art.CodiceArtista
                    AND F.DataFine IS NULL
            )AS Followers
        FROM Artisti Art
        WHERE Art.CodiceArtista = ?
        """;

    public static final String SELECT_ARTIST_BY_CODE =
        """
        SELECT Art.*
        FROM Artisti Art 
        WHERE Art.CodiceArtista = ?;
        """;

    public static final String SELECT_PODCAST =
        """
        SELECT Pod.* 
        FROM Podcast POD
        WHERE Pod.CodiceArtista = ?
        ORDER BY NomePodcast ASC
        """;
    // --- GENERI E BRANI ---
    public static final String SELECT_SONGS_BY_GENRE = 
        """
        SELECT 
            B.codiceBrano,
            C.Titolo,
            C.Durata,
            B.CodiceAlbum,
            APP.NomeGenere
        FROM Appartenenze APP
        JOIN Brani B ON APP.CodiceBrano = B.CodiceBrano
        JOIN Contenuti C ON B.CodiceBrano = C.CodiceContenuto
        WHERE APP.NomeGenere = ?
        """;

    public static final String SELECT_ALL_GENRES = 
        """
        SELECT NomeGenere 
        FROM Generi
        ORDER BY NomeGenere ASC
        """;

    // --- STATISTICHE PERSONALI DELL'UTENTE ---
    public static final String SELECT_PERSONAL_TOTALS_YEAR = 
        """
        SELECT COUNT(*) AS TotaleAscolti, SUM(DurataEvento) AS TotaleMinutiAscoltati
        FROM EventiAscolto
        WHERE Username = ? 
        AND YEAR(DataOra) = ?
        """;

    public static final String SELECT_PERSONAL_TOP_TRACKS = 
        """
        SELECT C.CodiceContenuto, C.Titolo, COUNT(*) AS NumeroAscolti
        FROM EventiAscolto E
        JOIN Contenuti C ON E.CodiceContenuto = C.CodiceContenuto
        WHERE E.Username = ? 
        AND YEAR(E.DataOra) = ?
        GROUP BY C.CodiceContenuto, C.Titolo
        ORDER BY NumeroAscolti DESC
        LIMIT 5
        """;

    public static final String SELECT_PERSONAL_TOP_ARTISTS = 
        """
        SELECT A.CodiceArtista, A.NomeDArte, COUNT(*) AS NumeroAscolti
        FROM (
            SELECT E.DataOra, C.CodiceArtista
            FROM EventiAscolto E
            JOIN Brani B ON E.CodiceContenuto = B.CodiceBrano
            JOIN Cantare C ON B.CodiceBrano = C.CodiceBrano
            WHERE E.Username = ?

            UNION ALL

            SELECT E.DataOra, P.CodiceArtista
            FROM EventiAscolto E
            JOIN Episodi EP ON E.CodiceContenuto = EP.CodiceEpisodio
            JOIN Podcast P ON EP.CodicePodcast = P.CodicePodcast
            WHERE E.Username = ?
        ) AS AscoltiArtista
        JOIN Artisti A ON AscoltiArtista.CodiceArtista = A.CodiceArtista
        WHERE YEAR(AscoltiArtista.DataOra) = ?
        GROUP BY A.CodiceArtista, A.NomeDArte
        ORDER BY NumeroAscolti DESC
        LIMIT 5
        """;

    public static final String SELECT_PERSONAL_TOP_GENRE = 
        """
        SELECT A.NomeGenere, COUNT(*) AS NumeroAscolti
        FROM EventiAscolto E
        JOIN Brani B ON E.CodiceContenuto = B.CodiceBrano
        JOIN Appartenenze A ON B.CodiceBrano = A.CodiceBrano
        WHERE E.Username = ? AND YEAR(E.DataOra) = ?
        GROUP BY A.NomeGenere
        ORDER BY NumeroAscolti DESC
        LIMIT 1
        """;

    // --- STATISTICHE GLOBALI (OP 22) ---
    public static final String SELECT_MOST_PLAYED_SONG = 
        """
        SELECT B.CodiceBrano, C.Titolo, COUNT(*) AS NumeroAscolti
        FROM EventiAscolto E
        JOIN Brani B ON E.CodiceContenuto = B.CodiceBrano
        JOIN Contenuti C ON B.CodiceBrano = C.CodiceContenuto 
        WHERE YEAR(E.DataOra) = ?
        GROUP BY B.CodiceBrano, C.Titolo
        ORDER BY NumeroAscolti DESC
        LIMIT 1
        """;

    public static final String SELECT_MOST_PLAYED_ARTIST = 
        """
        SELECT A.CodiceArtista, A.NomeDArte, COUNT(*) AS NumeroAscolti
        FROM (
            SELECT E.DataOra, C.CodiceArtista
            FROM EventiAscolto E
            JOIN Brani B ON E.CodiceContenuto = B.CodiceBrano
            JOIN Cantare C ON B.CodiceBrano = C.CodiceBrano

            UNION ALL

            SELECT E.DataOra, P.CodiceArtista
            FROM EventiAscolto E
            JOIN Episodi EP ON E.CodiceContenuto = EP.CodiceEpisodio
            JOIN Podcast P ON EP.CodicePodcast = P.CodicePodcast
        ) AS AscoltiArtista
        JOIN Artisti A ON AscoltiArtista.CodiceArtista = A.CodiceArtista
        WHERE YEAR(AscoltiArtista.DataOra) = ?
        GROUP BY A.CodiceArtista, A.NomeDArte
        ORDER BY NumeroAscolti DESC
        LIMIT 1
        """;

    public static final String SELECT_MOST_PLAYED_GENRE = 
        """
        SELECT A.NomeGenere, COUNT(*) AS NumeroAscolti
        FROM EventiAscolto E
        JOIN Brani B ON E.CodiceContenuto = B.CodiceBrano
        JOIN Appartenenze A ON B.CodiceBrano = A.CodiceBrano
        WHERE YEAR(E.DataOra) = ? 
        GROUP BY A.NomeGenere
        ORDER BY NumeroAscolti DESC
        LIMIT 1
        """;

    public static final String SELECT_YEARLY_AVERAGE_LISTENS = 
        """
        SELECT AVG(TotaleAscolti)
        FROM (
            SELECT COUNT(*) AS TotaleAscolti
            FROM EventiAscolto
            WHERE YEAR(DataOra) = ? 
            GROUP BY Username
        ) AS AscoltiPerUtente
        """;

    public static final String SELECT_USERS_ABOVE_AVG_LISTENS = 
        """
        SELECT E.Username, COUNT(*) AS NumeroAscolti
        FROM EventiAscolto E
        WHERE YEAR(E.DataOra) = ? 
        GROUP BY E.Username
        HAVING COUNT(*) > (
            SELECT AVG(TotaleAscolti)
            FROM (
                SELECT COUNT(*) AS TotaleAscolti
                FROM EventiAscolto
                WHERE YEAR(DataOra) = ? 
                GROUP BY Username ) AS AscoltiPerUtente
        )
        """;

    public static final String SELECT_GLOBAL_AVERAGE_RATING =
        """
        SELECT AVG(MediaVoti) 
        FROM Album 
        """;

    public static final String SELECT_ALBUMS_ABOVE_GLOBAL_AVG_RATING = 
        """
        SELECT CodiceAlbum, TitoloAlbum, MediaVoti
        FROM Album
        WHERE MediaVoti > (
            SELECT AVG(MediaVoti)
            FROM Album
        )
        """;

    public static final String SELECT_ALL_USERS = 
        """
        SELECT Username, Nome, Cognome, Email, Password, DataNascita, Paese, CreditoBonus 
        FROM Utenti
        """;

    public static final String FIND_USER_BY_USERNAME = 
        """
        SELECT Username, Nome, Cognome, Email, Password, DataNascita, Paese, CreditoBonus
        FROM Utenti 
        WHERE Username = ?
        """;

    private Queries() { }
}
