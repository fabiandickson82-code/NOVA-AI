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
                      SUM(CASE WHEN usage_reported=1 THEN 1 ELSE 0 END) AS metered_requests
               FROM ai_usage WHERE user_id=?""", (user["id"],)
        ).fetchone()
    return {"usage": dict(totals), "metering_status": "awaiting_provider_token_metadata"}
