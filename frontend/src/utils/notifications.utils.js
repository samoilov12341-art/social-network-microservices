export function getRouteByNotification(notification) {
  const postId = notification.targetId ?? notification.postId;
  const notificationId =
      notification.id ?? notification.notificationId;

  switch (notification.notificationType) {
    case "MESSAGE":
      return {
        name: "ImChat",
        params: {
          activeDialogId: notification.authorId,
        },
      };
    case "POST_REACTION":
      return {
        name: "Profile",
        query: {
          ...(postId ? { focusPost: String(postId) } : {}),
          ...(notificationId
              ? { focusPostRequest: String(notificationId) }
              : {}),
        },
      };

    case "POST_COMMENT":
    case "COMMENT_COMMENT":
    case "COMMENT_LIKE":
      return {
        name: "Profile",
        query: {
          ...(postId ? { openComments: String(postId) } : {}),
          ...(notificationId
              ? { openCommentsRequest: String(notificationId) }
              : {}),
        },
      };

    default:
      return {
        name: "ProfileId",
        params: {
          id: notification.authorId,
        },
      };
  }
}
