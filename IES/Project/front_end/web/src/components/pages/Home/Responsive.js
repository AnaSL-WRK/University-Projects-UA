import React, { Component } from "react";
import Slider from "react-slick";
import { Link } from 'react-router-dom';


import "slick-carousel/slick/slick.css";
import "slick-carousel/slick/slick-theme.css";

export default class Responsive extends Component {
  render() {
    var settings = {
      infinite: false,
      speed: 500,
      slidesToShow: 4,
      slidesToScroll: 4,
      initialSlide: 0,
      responsive: [
        {
          breakpoint: 1024,
          settings: {
            slidesToShow: 3,
            slidesToScroll: 3,
            infinite: true,
            dots: true
          }
        },
        {
          breakpoint: 600,
          settings: {
            slidesToShow: 2,
            slidesToScroll: 2,
            initialSlide: 2
          }
        },
        {
          breakpoint: 480,
          settings: {
            slidesToShow: 1,
            slidesToScroll: 1
          }
        }
      ]
    };
    return (
      <div className="responsive">
        <h2 className="responsiveTitle"
        >{this.props.title}</h2>
        <Slider {...settings}>
          <div>
            <div>
                <img className="responsiveImg"
                src="https://m.media-amazon.com/images/M/MV5BNTliYjlkNDQtMjFlNS00NjgzLWFmMWEtYmM2Mzc2Zjg3ZjEyXkEyXkFqcGdeQXVyMTkxNjUyNQ@@._V1_.jpg"
                alt="img1"/>
            </div>
          </div>
          <div>
                <div>
                    <img className="responsiveImg"
                    src="https://www.digitalartsonline.co.uk/cmsdata/slideshow/3662115/star-wars-last-jedi-poster.jpg"
                    alt="img2"/>
                </div>
          </div>
          <div>
                <div>
                    <img className="responsiveImg"
                    src="https://www.digitalartsonline.co.uk/cmsdata/slideshow/3662115/baby-driver-rory-hi-res.jpg"
                    alt="img3"/>
                </div>
          </div>
          <div>
                <Link to="/movie">
                    <div>
                        <img className="responsiveImg"
                        src="https://m.media-amazon.com/images/M/MV5BMTYwOTk0OTI0MF5BMl5BanBnXkFtZTgwOTA1NTM2MTI@._V1_FMjpg_UX790_.jpg"
                        alt="img4"/>
                    </div>
                </Link>
          </div>

          <div>
            <div>
                <img className="responsiveImg"
                src="https://m.media-amazon.com/images/M/MV5BNTliYjlkNDQtMjFlNS00NjgzLWFmMWEtYmM2Mzc2Zjg3ZjEyXkEyXkFqcGdeQXVyMTkxNjUyNQ@@._V1_.jpg"
                alt="img1"/>
            </div>
          </div>
          <div>
                <div>
                    <img className="responsiveImg"
                    src="https://www.digitalartsonline.co.uk/cmsdata/slideshow/3662115/star-wars-last-jedi-poster.jpg"
                    alt="img2"/>
                </div>
          </div>
          <div>
                <div>
                    <img className="responsiveImg"
                    src="https://www.digitalartsonline.co.uk/cmsdata/slideshow/3662115/baby-driver-rory-hi-res.jpg"
                    alt="img3"/>
                </div>
          </div>
          <div>
                <Link to="/movie">
                    <div>
                        <img className="responsiveImg"
                        src="https://m.media-amazon.com/images/M/MV5BMTYwOTk0OTI0MF5BMl5BanBnXkFtZTgwOTA1NTM2MTI@._V1_FMjpg_UX790_.jpg"
                        alt="img4"/>
                    </div>
                </Link>
          </div>
        </Slider>
      </div>
    );
  }
}