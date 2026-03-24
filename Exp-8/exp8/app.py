from flask import Flask, request, jsonify, render_template
import numpy as np
import pickle
import os

app = Flask(__name__, template_folder='.')

# Load models
lr_model = pickle.load(open("lr_model.pkl", "rb"))
scaler = pickle.load(open("scaler.pkl", "rb"))

lstm_model = None
sequence_length = 10

try:
    from tensorflow.keras.models import load_model
    if os.path.exists("lstm_model.h5"):
        lstm_model = load_model("lstm_model.h5")
except Exception as e:
    print("⚠️ LSTM model not available, working in Linear Regression only mode.", e)

# Load metadata and last window for multi-step LSTM forecast
try:
    model_meta = pickle.load(open("model_meta.pkl", "rb"))
    sequence_length = model_meta.get("sequence_length", sequence_length)
except Exception as e:
    print("⚠️ model_meta.pkl missing or unreadable:", e)
    model_meta = {"total_length": 0, "train_size": 0}

lstm_window = None
if os.path.exists("lstm_window.npy"):
    lstm_window = np.load("lstm_window.npy")

@app.route("/")
def home():
    return render_template("index.html")

@app.route("/predict", methods=["POST"])
def predict():
    try:
        data = request.get_json(force=True)
        days_ahead = int(data.get("days", 1))
        if days_ahead < 1:
            return jsonify({"error": "days must be >= 1"}), 400

        # linear regression future forecast
        start_x = model_meta.get("total_length", 0)
        future_x = np.arange(start_x, start_x + days_ahead).reshape(-1, 1)
        lr_future = lr_model.predict(future_x)
        lr_future = scaler.inverse_transform(lr_future.reshape(-1, 1)).flatten().tolist()

        lstm_future = []
        if lstm_model is not None and lstm_window is not None:
            window = lstm_window.reshape(1, sequence_length, 1).copy()
            for _ in range(days_ahead):
                pred = lstm_model.predict(window)
                lstm_future.append(pred[0, 0])
                window = np.roll(window, -1, axis=1)
                window[0, -1, 0] = pred[0, 0]
            lstm_future = scaler.inverse_transform(np.array(lstm_future).reshape(-1, 1)).flatten().tolist()

        return jsonify({
            "linear_regression": lr_future,
            "lstm": lstm_future
        })

    except Exception as e:
        return jsonify({"error": str(e)}), 500

if __name__ == "__main__":
    app.run(debug=True)
