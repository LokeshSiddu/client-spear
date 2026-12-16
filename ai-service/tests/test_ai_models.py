import pytest
import pandas as pd

from datetime import date, timedelta

from app.preprocessing import (
    preprocess_sales,
    monthly_sales,
    customer_features
)

from app.sales_forecasting import forecast_sales

from app.churn_prediction import (
    calculate_risk,
    predict_churn
)

from app.demand_prediction import (
    predict_product_demand
)

from app.recommendation_engine import (
    generate_recommendations
)


# Generate sample historical sales

@pytest.fixture
def sample_sales():

    current_month = pd.Timestamp.today().replace(day=1)

    months = pd.date_range(
        end=current_month - pd.DateOffset(months=1),
        periods=12,
        freq="MS"
    )

    records = []

    for index, month in enumerate(months, start=1):

        records.append({

            "id": index,

            "customerId": 101,

            "productName": "Laptop",

            "category": "Electronics",

            "quantity": index * 10,

            "totalAmount": index * 40000,

            "saleDate": month.strftime("%Y-%m-%d")

        })

    return records


# TEST 1: Data preprocessing

def test_preprocessing(sample_sales):

    df = preprocess_sales(sample_sales)

    assert len(df) == 12

    assert "year" in df.columns

    assert "month" in df.columns

    assert "revenuePerUnit" in df.columns


# TEST 2: Duplicate removal

def test_duplicate_removal(sample_sales):

    records = sample_sales + [sample_sales[0].copy()]

    df = preprocess_sales(records)

    assert len(df) == 12


# TEST 3: Invalid quantity

def test_invalid_quantity(sample_sales):

    sample_sales[0]["quantity"] = -5

    df = preprocess_sales(sample_sales)

    assert len(df) == 11


# TEST 4: Empty dataset

def test_empty_dataset():

    with pytest.raises(ValueError):

        preprocess_sales([])


# TEST 5: Monthly revenue

def test_monthly_sales(sample_sales):

    df = preprocess_sales(sample_sales)

    monthly = monthly_sales(df)

    assert len(monthly) == 12

    assert monthly["revenue"].sum() == 3120000


# TEST 6: Customer features

def test_customer_features(sample_sales):

    df = preprocess_sales(sample_sales)

    customers = customer_features(df)

    assert len(customers) == 1

    assert customers.iloc[0]["frequency"] == 12

    assert customers.iloc[0]["monetary"] == 3120000


# TEST 7: Sales forecasting

def test_sales_forecast(sample_sales):

    result = forecast_sales(sample_sales, 3)

    assert result["status"] == "success"

    assert len(result["forecast"]) == 3

    assert result["model"] == "Linear Regression"

    assert result["forecast"][0]["predictedRevenue"] == pytest.approx(
        520000
    )


# TEST 8: Forecast evaluation

def test_forecast_accuracy(sample_sales):

    result = forecast_sales(sample_sales, 3)

    evaluation = result["evaluation"]

    assert evaluation["linearRegressionMAE"] == pytest.approx(0)

    assert evaluation["linearRegressionRMSE"] == pytest.approx(0)


# TEST 9: Insufficient historical data

def test_insufficient_history(sample_sales):

    with pytest.raises(ValueError):

        forecast_sales(sample_sales[:3], 3)


# TEST 10: Customer risk scoring

def test_risk_scoring():

    assert calculate_risk(400, 1) == 100

    assert calculate_risk(200, 3) == 75

    assert calculate_risk(10, 10) == 0


# TEST 11: High-risk customer

def test_high_risk_customer():

    records = [
        {
            "id": 1,
            "customerId": 102,
            "productName": "Laptop",
            "category": "Electronics",
            "quantity": 10,
            "totalAmount": 600000,
            "saleDate": (
                date.today() - timedelta(days=400)
            ).isoformat()
        }
    ]

    result = predict_churn(records)

    assert result["highRiskCustomers"] == 1

    assert result["customers"][0]["riskLevel"] == "High"

    assert result["customers"][0]["riskScore"] == 100


# TEST 12: Product demand prediction

def test_product_demand(sample_sales):

    result = predict_product_demand(sample_sales, 3)

    assert result["predictedProducts"] == 1

    product = result["products"][0]

    assert product["productName"] == "Laptop"

    assert product["nextMonthDemand"] == 130

    assert product["totalPredictedDemand"] == 420

    assert product["demandTrend"] == "Increasing"


# TEST 13: Insufficient product history

def test_skipped_products(sample_sales):

    result = predict_product_demand(
        sample_sales[:3], 3
    )

    assert result["predictedProducts"] == 0

    assert result["skippedProductsCount"] == 1


# TEST 14: Recommendation engine

def test_recommendations(sample_sales):

    result = generate_recommendations(sample_sales)

    assert result["status"] == "success"

    assert result["totalRecommendations"] > 0

    assert result["totalRecommendations"] == (
        result["highPriority"]
        + result["mediumPriority"]
        + result["lowPriority"]
    )


# TEST 15: Recommendation priority sorting

def test_recommendation_priority(sample_sales):

    result = generate_recommendations(sample_sales)

    order = {
        "High": 0,
        "Medium": 1,
        "Low": 2
    }

    priorities = [
        order[item["priority"]]
        for item in result["recommendations"]
    ]

    assert priorities == sorted(priorities)