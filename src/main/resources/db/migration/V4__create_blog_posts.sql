CREATE TABLE blog_posts (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    author_id BIGINT NULL,
    title VARCHAR(180) NOT NULL,
    category VARCHAR(60) NOT NULL,
    summary VARCHAR(400) NOT NULL,
    content TEXT NOT NULL,
    cover_style VARCHAR(20) NOT NULL DEFAULT 'rose',
    created_at DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)),
    updated_at DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)),
    CONSTRAINT fk_blog_posts_author FOREIGN KEY (author_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT chk_blog_posts_cover_style CHECK (cover_style IN ('rose', 'mint', 'blue')),
    INDEX ix_blog_posts_created (created_at, id)
) DEFAULT CHARACTER SET utf8mb4;

-- Переносим три демонстрационные статьи, которые раньше были зашиты в BlogPage.tsx.
INSERT INTO blog_posts (title, category, summary, content, cover_style, created_at, updated_at)
VALUES
(
    'Как кольцо считает пульс',
    'Технологии',
    'Датчик на пальце читает сигнал точнее, чем на запястье.',
    'Умное кольцо AURING использует датчики, расположенные на внутренней стороне корпуса. Они считывают изменения оптического сигнала и помогают отслеживать пульс.\n\nДанные с датчиков обрабатываются устройством и передаются в приложение.',
    'rose',
    '2026-10-12 12:00:00',
    '2026-10-12 12:00:00'
),
(
    'Как подобрать размер кольца',
    'Советы',
    'Три простых способа измерить палец дома.',
    'Чтобы кольцо было комфортным, важно правильно подобрать размер. Измеряйте палец в течение дня, когда температура тела обычная.\n\nКольцо должно проходить через сустав с небольшим усилием и не сдавливать палец.',
    'mint',
    '2026-09-28 12:00:00',
    '2026-09-28 12:00:00'
),
(
    'Оплата касанием: как это работает',
    'Технологии',
    'Что происходит, когда вы подносите кольцо к терминалу.',
    'Бесконтактная оплата использует технологию NFC. Для оплаты достаточно поднести совместимое устройство к терминалу и дождаться подтверждения операции.\n\nПеред использованием функции необходимо выполнить настройку в приложении и убедиться, что банк поддерживает выбранный способ оплаты.',
    'blue',
    '2026-09-05 12:00:00',
    '2026-09-05 12:00:00'
);
