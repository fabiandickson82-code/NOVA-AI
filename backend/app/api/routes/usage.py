from fastapi import APIRouter, Depends

from app.core.auth import get_current_user
from app.core.database import get_connection

router = APIRouter(prefix="/usage", tags=["usage"])


@router.get("/me")
def my_usage(user=Depends(get_current_user)):
    with get_connection() as connection:
        totals = connection.execute(
            """SELECT COUNT(*) AS requests,
                      COALESCE(SUM(total_tokens), 0) AS total_tokens,
                      COALESCE(SUM(estimated_cost), 0) AS estimated_cost,
                      COALESCE(SUM(CASE WHEN usage_reported=1 THEN 1 ELSE 0 END), 0) AS metered_requests
               FROM ai_usage WHERE user_id=?""", (user["id"],)
        ).fetchone()

    usage = dict(totals)
    requests = usage["requests"]
    metered = usage["metered_requests"]
    if requests == 0:
        metering_status = "no_usage_yet"
    elif metered == requests:
        metering_status = "provider_token_metadata_available"
    elif metered:
        metering_status = "partially_metered"
    else:
        metering_status = "awaiting_provider_token_metadata"

    return {"usage": usage, "metering_status": metering_status}
