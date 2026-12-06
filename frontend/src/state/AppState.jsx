import React, { createContext, useContext, useReducer } from "react";

const initialState = {
  session: null,
  vehicles: [],
  spaces: [],
  reservations: [],
  notifications: []
};

function reducer(state, action) {
  switch (action.type) {
    case "session/set": return { ...state, session: action.payload };
    case "session/clear": return { ...initialState };
    case "vehicles/set": return { ...state, vehicles: action.payload };
    case "vehicles/upsert": {
      const found = state.vehicles.some((item) => item.id === action.payload.id);
      return { ...state, vehicles: found
        ? state.vehicles.map((item) => item.id === action.payload.id ? action.payload : item)
        : [...state.vehicles, action.payload] };
    }
    case "vehicles/remove": return { ...state, vehicles: state.vehicles.filter((item) => item.id !== action.payload) };
    case "spaces/set": return { ...state, spaces: action.payload };
    case "reservations/set": return { ...state, reservations: action.payload };
    case "reservations/upsert": {
      const found = state.reservations.some((item) => item.id === action.payload.id);
      return { ...state, reservations: found
        ? state.reservations.map((item) => item.id === action.payload.id ? action.payload : item)
        : [...state.reservations, action.payload] };
    }
    case "reservations/remove": return { ...state, reservations: state.reservations.filter((item) => item.id !== action.payload) };
    case "notifications/set": return { ...state, notifications: action.payload };
    default: return state;
  }
}

const AppContext = createContext(null);

export function AppProvider({ children }) {
  const [state, dispatch] = useReducer(reducer, initialState);
  return <AppContext.Provider value={{ state, dispatch }}>{children}</AppContext.Provider>;
}

export function useAppState() {
  const context = useContext(AppContext);
  if (!context) throw new Error("useAppState debe usarse dentro de AppProvider");
  return context;
}
