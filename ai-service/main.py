from app.recommendation_engine import generate_recommendations
from app.schemas import DemandRequest
from app.demand_prediction import predict_product_demand
from fastapi import FastAPI, HTTPException
from app.schemas import ForecastRequest
from app.churn_prediction import predict_churn
from app.sales_forecasting import forecast_sales
from app.schemas import SalesDataRequest

from app.preprocessing import (
    preprocess_sales,
    monthly_sales,
    yearly_sales,
    customer_features
)


app = FastAPI(
    title="Client Sphere AI Service",
    description="Machine Learning Service for CRM",
    version="1.0.0"
)


@app.get("/")
def home():

    return {
        "application": "Client Sphere",
        "service": "Artificial Intelligence",
        "status": "Running"
    }


@app.get("/health")
def health_check():

    return {
        "status": "UP",
        "service": "Client Sphere AI Service"
    }


@app.get("/features")
def features():

    return {
        "planned_features": [
            "Sales Forecasting",
            "Customer Churn Risk",
            "Product Demand Prediction",
            "Intelligent Recommendations"
        ]
    }


@app.post("/preprocess")
def prepare_data(request: SalesDataRequest):

    try:

        records = [
            sale.model_dump(mode="json")
            for sale in request.sales
        ]

        df = preprocess_sales(records)

        monthly = monthly_sales(df)

        yearly = yearly_sales(df)

        customers = customer_features(df)

        return {
            "status": "success",

            "originalRecords": len(records),

            "validRecords": len(df),

            "removedRecords": len(records) - len(df),

            "totalRevenue": float(
                df["totalAmount"].sum()
            ),

            "monthlySales": monthly.to_dict(
                orient="records"
            ),

            "yearlySales": yearly.to_dict(
                orient="records"
            ),

            "customerFeatures": customers.to_dict(
                orient="records"
            )
        }

    except ValueError as error:

        raise HTTPException(
            status_code=400,
            detail=str(error)
        )
    
@app.post("/forecast/sales")
def predict_sales(request: ForecastRequest):

    try:
        records = [
            sale.model_dump(mode="json")
            for sale in request.sales
        ]

        return forecast_sales(
            records,
            request.forecastMonths
        )

    except ValueError as error:
        raise HTTPException(
            status_code=400,
            detail=str(error)
        )
@app.post("/predict/churn")
def customer_churn(request: SalesDataRequest):
    try:
        records = [
            sale.model_dump(mode="json")
            for sale in request.sales
        ]

        return predict_churn(records)

    except ValueError as error:
        raise HTTPException(
            status_code=400,
            detail=str(error)
        )
@app.post("/predict/demand")
def product_demand(request: DemandRequest):
    try:
        records = [
            sale.model_dump(mode="json")
            for sale in request.sales
        ]

        return predict_product_demand(
            records,
            request.forecastMonths
        )

    except ValueError as error:
        raise HTTPException(
            status_code=400,
            detail=str(error)
        )   
@app.post("/recommendations")
def business_recommendations(request: SalesDataRequest):
    try:
        records = [
            sale.model_dump(mode="json")
            for sale in request.sales
        ]

        return generate_recommendations(records)

    except ValueError as error:
        raise HTTPException(
            status_code=400,
            detail=str(error)
        )            