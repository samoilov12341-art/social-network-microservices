CREATE TABLE IF NOT EXISTS friend_ships
(
    id UUID NOT NULL,
    src_person_id UUID NOT NULL,
    dst_person_id UUID NOT NULL,
    status_code VARCHAR(255) NOT NULL,

    CONSTRAINT pk_friend_ships
    PRIMARY KEY (id),

    CONSTRAINT uk_friend_ships_src_dst
    UNIQUE (src_person_id, dst_person_id)
);