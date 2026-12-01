package ru.skillbox.socialnetwork.common.kafka.enums;

public enum CodeError {
    //Common
    //UNAUTHORIZED
    TOKEN_EXPIRED, //токен просрочен
    TOKEN_IS_EMPTY, //токен пустой
    TOKEN_INVALID, //недействительный токен
    TOKEN_ID_MISSING, //отсутствует id пользователя в jwt
    CANNOT_PARSE_JWT, //не удалось разобрать jwt
    UNKNOWN_ERROR, //неизвестная ошибка

    //mc-notification
    //NOT FOUND
    SETTINGS_NOT_FOUND, //настройки не найдены
    RECIPIENTS_IS_EMPTY, //получатели не найдены

    //mc-post
    //NOT FOUND
    POST_NOT_FOUND, //пост не найден
    COMMENT_NOT_FOUND, //комментарий не найден
    RECIPIENT_NOT_FOUND, //получатель не найден
    //CONFLICT
    POST_EDIT_FORBIDDEN, //пост нельзя изменить так как под ним уже есть комментарии или реакции

    //mc-account
    //NOT FOUND
    ACCOUNT_NOT_FOUND, //аккаунт не найден
    //BAD REQUEST
    INVALID_AGE_RANGE, //неверный возрастной диапазон
    INVALID_USER_CHANGE, //некорректная попытка изменения данных пользователя
    INVALID_USER_REGISTERED, //некорректная попытка регистрации пользователя
    //GONE
    ACCOUNT_DELETED,

    //mc-friend
    //BAD REQUEST
    YOU_BLOCKED_BY_USER, //вы заблокированы этим пользователем
    NOT_POSSIBLE_FRIEND_REQUEST, //невозможно отправить заявку в друзья
    NOT_POSSIBLE_ACCEPT_REQUEST, //невозможно принять запрос в друзья
    NOT_POSSIBLE_UNBLOCK_USER, //невозможно разблокировать данного пользователя
    NOT_POSSIBLE_SUBSCRIBE_USER, //невозможно подписаться на данного пользователя
    NOT_CONNECTION_USER, //с этим пользователем у вас нет никакой связи
    USER_ALREADY_BLOCKED, //пользователь уже заблокирован

    //mc-auth
    //BAD REQUEST
    CAPTCHA_INVALID_OR_EXPIRED, //капча недействительна или срок действия истек
    PASSWORDS_NOT_MATCH, //пароли не совпадают
    PASSWORD_MATCHES_OLD, //пароль соответствует старому
    CURRENT_PASSWORD_INVALID, //неверно указан текущий пароль
    EMAIL_INCORRECT,
    FIRST_NAME_INCORRECT,
    LAST_NAME_INCORRECT,
    PASSWORD_INCORRECT,
    EMAIL_VERIFICATION_TOKEN_INVALID,
    //UNAUTHORIZED
    INVALID_PASSWORD, //неверный пароль
    //NOT FOUND
    USER_NOT_FOUND, //пользователь не найден
    //CONFLICT
    USER_ALREADY_EXISTS, //пользователь уже существует
    EMAIL_VERIFICATION_TOKEN_ALREADY_USED, //пользователь открыл повторно ссылку на подтверждение почты
    //FORBIDDEN
    USER_BLOCKED_BY_SYSTEM, //пользователь заблокирован системой
    USER_DELETED_BY_SYSTEM, //пользователь удалён системой
    EMAIL_NOT_VERIFIED,
    //GONE
    EMAIL_VERIFICATION_TOKEN_EXPIRED, //срок действия ссылки истёк

    //mc-geo
    //NOT FOUND
    ERROR_RECEIVING_THE_OBJECT, //ошибка при получении объекта
    RESOURCE_NOT_FOUND, //ресурс не найден по пути
    //BAD REQUEST
    VALIDATION_ERROR, //ошибка валидации
    //INTERNAL_SERVER_ERROR
    DATA_ACCESS_ERROR, //ошибка доступа к данным
    INTERNAL_SERVER_ERROR, //внутренняя ошибка сервера

    //mc-dialog
    //GONE
    NOT_POSSIBLE_SEND_MESSAGE_DELETED_USER, //Нельзя отправить сообщение удалённому пользователю
    SENDING_MESSAGES_DELETED_ACCOUNT, //Отправка сообщений с удалённого аккаунта невозможна
    YOUR_ACCOUNT_DELETED, //Ваш аккаунт удалён
    RECIPIENT_ACCOUNT_DELETED, //Аккаунт получателя удалён

    //BAD REQUEST
    USER_NOT_PARTICIPANT_DIALOGUE, //Пользователь не является участником диалога
    SEND_MESSAGE_TO_YOURSELF, //Нельзя отправить сообщение самому себе
}
