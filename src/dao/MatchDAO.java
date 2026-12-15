package dao;

import exceptions.StorageException;
import models.MatchLevel;
import models.MatchResult;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * File-backed Data Access Object for Smart Matching results (data/store/matches.dat).
 */
public class MatchDAO extends BaseDAO {

    private final List<MatchResult> matches = new ArrayList<>();
    private int nextId = 1;

    public MatchDAO() {
        this(DEFAULT_STORE_DIR);
    }

    public MatchDAO(String storageDir) {
        super(storageDir, "matches.dat");
        load();
    }

    private synchronized void load() {
        matches.clear();
        nextId = 1;
        try {
            for (String line : readAllLines()) {
                try {
                    List<String> c = splitCells(line);
                    if (c.size() < 7) {
                        System.err.println("[MatchDAO] Skipping malformed record: " + line);
                        continue;
                    }
                    Integer matchId = Integer.valueOf(c.get(0));
                    Integer lostId = Integer.valueOf(c.get(1));
                    Integer foundId = Integer.valueOf(c.get(2));
                    Double score = Double.valueOf(c.get(3));
                    MatchLevel level = MatchLevel.valueOf(c.get(4));
                    Boolean reviewed = Boolean.valueOf(c.get(5));
                    LocalDateTime matchedAt = parseDateTime(c.get(6));

                    matches.add(new MatchResult(matchId, lostId, foundId, score, level, reviewed, matchedAt));
                    if (matchId >= nextId) {
                        nextId = matchId + 1;
                    }
                } catch (Exception lineEx) {
                    System.err.println("[MatchDAO] Skipping corrupted line: " + lineEx.getMessage());
                }
            }
        } catch (Exception e) {
            System.err.println("[MatchDAO] Failed loading matches.dat: " + e.getMessage());
        }
    }

    private void saveToFile() throws StorageException {
        List<String> lines = new ArrayList<>();
        for (MatchResult m : matches) {
            lines.add(joinCells(
                    String.valueOf(m.getMatchId()),
                    String.valueOf(m.getLostId()),
                    String.valueOf(m.getFoundId()),
                    String.valueOf(m.getMatchScore()),
                    m.getMatchLevel().name(),
                    String.valueOf(Boolean.TRUE.equals(m.getAdminReviewed())),
                    m.getMatchedAt() != null ? m.getMatchedAt().toString() : ""
            ));
        }
        writeAllLines(lines);
    }

    public synchronized int saveOrUpdate(MatchResult match) throws StorageException {
        if (match == null || match.getLostId() == null || match.getFoundId() == null
                || match.getMatchScore() == null) {
            throw new IllegalArgumentException("MatchResult requires lostId, foundId, and matchScore.");
        }
        double score = Math.max(0.0, Math.min(100.0, match.getMatchScore()));
        MatchLevel level = MatchLevel.fromScore(score);
        match.setMatchScore(score);
        match.setMatchLevel(level);

        MatchResult existing = findByLostAndFound(match.getLostId(), match.getFoundId());
        if (existing != null) {
            existing.setMatchScore(score);
            existing.setMatchLevel(level);
            existing.setMatchedAt(LocalDateTime.now());
            match.setMatchId(existing.getMatchId());
            saveToFile();
            return existing.getMatchId();
        }

        int id = nextId++;
        match.setMatchId(id);
        if (match.getMatchedAt() == null) {
            match.setMatchedAt(LocalDateTime.now());
        }
        matches.add(match);
        saveToFile();
        return id;
    }

    public synchronized MatchResult findById(int matchId) {
        for (MatchResult m : matches) {
            if (m.getMatchId() != null && m.getMatchId() == matchId) {
                return m;
            }
        }
        return null;
    }

    public synchronized MatchResult findByLostAndFound(int lostId, int foundId) {
        for (MatchResult m : matches) {
            if (m.getLostId() != null && m.getLostId() == lostId
                    && m.getFoundId() != null && m.getFoundId() == foundId) {
                return m;
            }
        }
        return null;
    }

    public synchronized List<MatchResult> findAll() {
        List<MatchResult> copy = new ArrayList<>(matches);
        Collections.sort(copy);
        return copy;
    }

    public synchronized List<MatchResult> findByLostId(int lostId) {
        List<MatchResult> res = new ArrayList<>();
        for (MatchResult m : matches) {
            if (m.getLostId() != null && m.getLostId() == lostId) {
                res.add(m);
            }
        }
        Collections.sort(res);
        return res;
    }

    public synchronized List<MatchResult> findByFoundId(int foundId) {
        List<MatchResult> res = new ArrayList<>();
        for (MatchResult m : matches) {
            if (m.getFoundId() != null && m.getFoundId() == foundId) {
                res.add(m);
            }
        }
        Collections.sort(res);
        return res;
    }

    public synchronized List<MatchResult> findByMinScore(double minScore) {
        List<MatchResult> res = new ArrayList<>();
        for (MatchResult m : matches) {
            if (m.getMatchScore() != null && m.getMatchScore() >= minScore) {
                res.add(m);
            }
        }
        Collections.sort(res);
        return res;
    }

    public synchronized boolean markReviewed(int matchId, boolean reviewed) throws StorageException {
        MatchResult m = findById(matchId);
        if (m == null) {
            return false;
        }
        m.setAdminReviewed(Boolean.valueOf(reviewed));
        saveToFile();
        return true;
    }

    public synchronized boolean deleteById(int matchId) throws StorageException {
        for (int i = 0; i < matches.size(); i++) {
            MatchResult m = matches.get(i);
            if (m.getMatchId() != null && m.getMatchId() == matchId) {
                matches.remove(i);
                saveToFile();
                return true;
            }
        }
        return false;
    }
}
