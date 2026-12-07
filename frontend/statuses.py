ALLOWED_TRANSITIONS = {
    "SUBMITTED": ["ASSIGNED"],
    "ASSIGNED": ["IN_PROGRESS"],
    "IN_PROGRESS": [
        "AWAITING_INFORMATION",
        "COMPLETED",
        "REJECTED"
    ],
    "AWAITING_INFORMATION": [
        "IN_PROGRESS",
        "REJECTED"
    ],
    "COMPLETED": [],
    "REJECTED": []
}


def is_valid_transition(current_status, new_status):

    allowed_statuses = ALLOWED_TRANSITIONS.get(
        current_status,
        []
    )

    return new_status in allowed_statuses

