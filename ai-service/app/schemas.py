from datetime import date
from decimal import Decimal
from typing import List

from pydantic import BaseModel, Field


class SaleRecord(BaseModel):

    id: int = Field(gt=0)

    customerId: int = Field(gt=0)

    productName: str = Field(min_length=1)

    category: str = "Uncategorized"

    quantity: int = Field(gt=0)

    totalAmount: Decimal = Field(ge=0)

    saleDate: date


class SalesDataRequest(BaseModel):

    sales: List[SaleRecord]
    
class ForecastRequest(SalesDataRequest):

    forecastMonths: int = Field(
        default=3,
        ge=1,
        le=12
    )
class DemandRequest(SalesDataRequest):

    forecastMonths: int = Field(
        default=3,
        ge=1,
        le=12
    )