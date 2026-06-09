import React from "react";
import { BrowserRouter, Route, Routes } from 'react-router-dom';

import { Home } from '../pages/Home/Home';
import { InfoMovie } from '../pages/InfoMovie/InfoMovie';

export const AppRoutes = () => {
    return(
        <BrowserRouter>
            <Routes>
                <Route path="/" element={<Home/>} />
                <Route path="/movie" element={<InfoMovie />} />
                <Route path="*" element={<Home/>}/>
            </Routes>
        </BrowserRouter>
    );
}