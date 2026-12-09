CREATE TABLE IF NOT EXISTS historique_tache (
  id_historique INT NOT NULL AUTO_INCREMENT,
  id_tache INT NOT NULL,
  id_utilisateur INT DEFAULT NULL,
  avancement_avant INT NOT NULL,
  avancement_apres INT NOT NULL,
  commentaire VARCHAR(500) DEFAULT NULL,
  date_modification DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id_historique),
  KEY idx_historique_tache_date (id_tache, date_modification),
  CONSTRAINT fk_historique_tache FOREIGN KEY (id_tache)
    REFERENCES tache (id_tache) ON DELETE CASCADE,
  CONSTRAINT fk_historique_utilisateur FOREIGN KEY (id_utilisateur)
    REFERENCES utilisateur (id_user) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
