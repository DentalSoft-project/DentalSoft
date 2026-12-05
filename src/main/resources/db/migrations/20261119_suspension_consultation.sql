USE dentalsoftbd;

ALTER TABLE consultation
    MODIFY COLUMN statut ENUM(
        'EN_COURS',
        'SUSPENDUE',
        'TERMINEE',
        'ANNULEE'
    ) NOT NULL DEFAULT 'EN_COURS';
